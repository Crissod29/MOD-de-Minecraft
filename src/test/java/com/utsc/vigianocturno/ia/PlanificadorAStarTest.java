package com.utsc.vigianocturno.ia;

import com.utsc.vigianocturno.config.ConfiguracionMod;
import org.junit.jupiter.api.Test;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class PlanificadorAStarTest {

    private MapaLocal crearMapaPlano(int radio) {
        MapaLocal mapa = new MapaLocal(-radio, radio, -radio, radio);
        for (int x = -radio; x <= radio; x++) {
            for (int z = -radio; z <= radio; z++) {
                mapa.registrarTransitable(x, 64, z, 0.0);
            }
        }
        return mapa;
    }

    @Test
    void cp01_rutaPlanoSinMobsEsLaMasCorta() {
        MapaLocal mapa = crearMapaPlano(20);
        PlanificadorAStar aStar = new PlanificadorAStar();
        ResultadoRuta res = aStar.calcularRuta(mapa, new Celda(0, 64, 0), new Celda(10, 64, 0),
                Collections.emptyList(), 4000, false);

        assertTrue(res.esValida());
        assertEquals(11, res.celdas.size());
        assertEquals(10.0, res.costoTotal, 0.01);
    }

    @Test
    void cp02_muroEntreJugadorYDestinoLoRodea() {
        MapaLocal mapa = new MapaLocal(-20, 20, -20, 20);
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                if (x == 5 && z >= -3 && z <= 3) continue;
                mapa.registrarTransitable(x, 64, z, 0.0);
            }
        }
        PlanificadorAStar aStar = new PlanificadorAStar();
        ResultadoRuta res = aStar.calcularRuta(mapa, new Celda(0, 64, 0), new Celda(10, 64, 0),
                Collections.emptyList(), 4000, false);

        assertTrue(res.esValida());
        assertTrue(res.celdas.stream().noneMatch(c -> c.x == 5 && c.z >= -3 && c.z <= 3));
    }

    @Test
    void cp04_zombiEnRutaSeRodeaSinPisarNucleo() {
        MapaLocal mapa = crearMapaPlano(20);
        ConfiguracionMod cfg = new ConfiguracionMod();
        EvaluadorRiesgo eval = new EvaluadorRiesgo();

        DatosMob zombi = new DatosMob(1, TipoMob.ZOMBI, 5.5, 64, 0.5, 0, 0, true, true);
        List<ZonaRiesgo> zonas = eval.evaluar(List.of(zombi), cfg);

        PlanificadorAStar aStar = new PlanificadorAStar();
        ResultadoRuta res = aStar.calcularRuta(mapa, new Celda(0, 64, 0), new Celda(10, 64, 0),
                zonas, 4000, false);

        assertTrue(res.esValida());
        for (Celda c : res.celdas) {
            for (ZonaRiesgo z : zonas) {
                if (!z.esPrediccion) assertFalse(z.estaEnNucleo(c));
            }
        }
    }

    @Test
    void cp05_creeperGeneraMayorDesvioQueZombi() {
        MapaLocal mapa = crearMapaPlano(25);
        ConfiguracionMod cfg = new ConfiguracionMod();
        EvaluadorRiesgo eval = new EvaluadorRiesgo();
        PlanificadorAStar aStar = new PlanificadorAStar();

        List<ZonaRiesgo> zonaZombi = eval.evaluar(
                List.of(new DatosMob(1, TipoMob.ZOMBI, 10.5, 64, 0.5, 0, 0, true, true)), cfg);
        List<ZonaRiesgo> zonaCreeper = eval.evaluar(
                List.of(new DatosMob(2, TipoMob.CREEPER, 10.5, 64, 0.5, 0, 0, true, true)), cfg);

        ResultadoRuta rutaZombi = aStar.calcularRuta(mapa, new Celda(0, 64, 0), new Celda(20, 64, 0), zonaZombi, 4000, false);
        ResultadoRuta rutaCreeper = aStar.calcularRuta(mapa, new Celda(0, 64, 0), new Celda(20, 64, 0), zonaCreeper, 4000, false);

        double maxDesvioZombi = rutaZombi.celdas.stream().mapToDouble(c -> Math.abs(c.z)).max().orElse(0);
        double maxDesvioCreeper = rutaCreeper.celdas.stream().mapToDouble(c -> Math.abs(c.z)).max().orElse(0);

        assertTrue(maxDesvioCreeper > maxDesvioZombi);
    }
}