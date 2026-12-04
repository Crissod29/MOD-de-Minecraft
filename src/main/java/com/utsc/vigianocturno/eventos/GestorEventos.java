package com.utsc.vigianocturno.eventos;

import com.utsc.vigianocturno.config.ConfiguracionMod;
import com.utsc.vigianocturno.ia.*;
import com.utsc.vigianocturno.mundo.DetectorMobs;
import com.utsc.vigianocturno.mundo.LectorTerreno;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class GestorEventos {
    private static final Logger LOGGER = LoggerFactory.getLogger("VigíaNocturno");

    private final DetectorMobs detector = new DetectorMobs();
    private final LectorTerreno lector = new LectorTerreno();
    private final EvaluadorRiesgo evaluador = new EvaluadorRiesgo();
    private final PlanificadorAStar planificador = new PlanificadorAStar();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "VigiaNocturno-IA");
        t.setDaemon(true);
        return t;
    });

    private final AtomicBoolean calculando = new AtomicBoolean(false);
    private volatile ResultadoRuta rutaVigente = ResultadoRuta.vacia();
    private volatile List<ZonaRiesgo> zonasVigentes = Collections.emptyList();
    private volatile Celda destinoActual = null;

    private Set<Integer> idsMobsAnteriores = new HashSet<>();
    private int ticksDesdeUltimoCalculo = 0;
    private long ultimoCambioRutaMs = 0;
    private float saludAnterior = -1f;

    public void setDestino(Celda destino) {
        this.destinoActual = destino;
        this.rutaVigente = ResultadoRuta.vacia();
    }

    public Celda getDestino() { return destinoActual; }
    public ResultadoRuta getRutaVigente() { return rutaVigente; }
    public List<ZonaRiesgo> getZonasVigentes() { return zonasVigentes; }

    public void onClientTick(MinecraftClient client, ConfiguracionMod cfg, RegistradorMetricas metricas) {
        if (client.player == null || client.world == null) return;

        float saludActual = client.player.getHealth();
        if (saludAnterior > 0 && saludActual < saludAnterior) {
            metricas.danioRecibidoTotal += (saludAnterior - saludActual);
        }
        saludAnterior = saludActual;

        // Comprobar si el jugador llegó a su destino (casa / punto marcado)
        Celda dest = this.destinoActual;
        if (dest != null) {
            double distDestino = Math.hypot(
                    (dest.x + 0.5) - client.player.getX(),
                    (dest.z + 0.5) - client.player.getZ()
            );
            if (distDestino <= 2.5) {
                this.destinoActual = null;
                this.rutaVigente = ResultadoRuta.vacia();
                client.player.sendMessage(Text.literal("§a[Vigía] ¡Has llegado a tu destino!"), false);
            }
        }

        List<DatosMob> mobs = detector.detectar(client, cfg.radioDeteccion);
        List<ZonaRiesgo> nuevasZonas = evaluador.evaluar(mobs, cfg);
        this.zonasVigentes = nuevasZonas;

        boolean emergenciaPorCercania = false;
        Set<Integer> idsActuales = new HashSet<>();
        for (DatosMob m : mobs) {
            idsActuales.add(m.id);
            double dist = Math.hypot(m.x - client.player.getX(), m.z - client.player.getZ());
            if (dist <= 3.0) metricas.encuentrosCercanos++;
            if (dist < cfg.distanciaEmergencia) emergenciaPorCercania = true;
        }

        boolean mobNuevo = !idsActuales.equals(idsMobsAnteriores) && !idsActuales.isEmpty();
        idsMobsAnteriores = idsActuales;

        if (destinoActual == null && !emergenciaPorCercania) return;

        ticksDesdeUltimoCalculo++;
        boolean disparador = mobNuevo
                || emergenciaPorCercania
                || jugadorFueraDeRuta(client)
                || mobAmenazaRuta(mobs, cfg.distanciaAmenazaRuta)
                || ticksDesdeUltimoCalculo >= cfg.ticksRecalculoPeriodico;

        if (disparador && !calculando.get()) {
            ticksDesdeUltimoCalculo = 0;
            ejecutarCalculoAsincrono(client, cfg, nuevasZonas, emergenciaPorCercania, metricas);
        }
    }

    private void ejecutarCalculoAsincrono(MinecraftClient client, ConfiguracionMod cfg,
                                          List<ZonaRiesgo> zonas, boolean emergenciaCercana,
                                          RegistradorMetricas metricas) {
        calculando.set(true);
        MapaLocal mapa = lector.tomarInstantanea(client, cfg);
        Celda origen = new Celda(client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ());
        Celda objetivo = emergenciaCercana ? buscarRefugioMasCercano(origen, cfg) : destinoActual;

        executor.submit(() -> {
            try {
                ResultadoRuta nueva = planificador.calcularRuta(
                        mapa, origen, objetivo, zonas, cfg.maxNodosAStar, emergenciaCercana);

                if (!nueva.esValida() && !emergenciaCercana) {
                    Celda refugio = buscarRefugioMasCercano(origen, cfg);
                    nueva = planificador.calcularRuta(mapa, origen, refugio, zonas, cfg.maxNodosAStar, true);
                }

                metricas.registrarTiempo(nueva.tiempoMs);
                evaluarAdopcion(nueva, cfg);
            } catch (Exception e) {
                LOGGER.error("[RNF-07] Error calculando ruta: {}", e.getMessage());
            } finally {
                calculando.set(false);
            }
        });
    }

    private void evaluarAdopcion(ResultadoRuta nueva, ConfiguracionMod cfg) {
        if (!nueva.esValida()) return;
        long ahora = System.currentTimeMillis();
        if (ahora - ultimoCambioRutaMs < cfg.enfriamientoCambioMs) return;

        if (!rutaVigente.esValida() || nueva.modoEmergencia) {
            rutaVigente = nueva;
            ultimoCambioRutaMs = ahora;
            return;
        }

        double mejora = (rutaVigente.costoTotal - nueva.costoTotal) / rutaVigente.costoTotal;
        if (mejora >= cfg.umbralMejoraRuta) {
            rutaVigente = nueva;
            ultimoCambioRutaMs = ahora;
        }
    }

    private boolean jugadorFueraDeRuta(MinecraftClient client) {
        if (!rutaVigente.esValida()) return true;
        Celda pos = new Celda(client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ());
        return rutaVigente.celdas.stream().noneMatch(c -> c.distanciaHorizontal(pos) <= 2.5);
    }

    private boolean mobAmenazaRuta(List<DatosMob> mobs, double umbral) {
        if (!rutaVigente.esValida()) return false;
        for (DatosMob m : mobs) {
            for (Celda c : rutaVigente.celdas) {
                if (c.distanciaHorizontal(m.x, m.z) < umbral) return true;
            }
        }
        return false;
    }

    private Celda buscarRefugioMasCercano(Celda origen, ConfiguracionMod cfg) {
        if (cfg.refugios.isEmpty()) return origen;
        ConfiguracionMod.Refugio mejor = cfg.refugios.get(0);
        double minDist = Double.MAX_VALUE;
        for (ConfiguracionMod.Refugio r : cfg.refugios) {
            double d = Math.hypot(r.x - origen.x, r.z - origen.z);
            if (d < minDist) {
                minDist = d;
                mejor = r;
            }
        }
        return new Celda(mejor.x, mejor.y, mejor.z);
    }
}