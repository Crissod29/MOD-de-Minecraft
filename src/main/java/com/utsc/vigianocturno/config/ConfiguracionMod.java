package com.utsc.vigianocturno.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConfiguracionMod {
    public int radioDeteccion = 32;
    public int ventanaTerreno = 64;
    public int maxNodosAStar = 4000;
    public double factorNucleoProhibido = 0.4;
    public double umbralMejoraRuta = 0.15;
    public long enfriamientoCambioMs = 500;
    public double distanciaEmergencia = 5.0;
    public double distanciaAmenazaRuta = 4.0;
    public int ticksRecalculoPeriodico = 10;

    public double recargoOscuridad = 0.5;
    public double recargoPeligroAdyacente = 1.0;

    public Map<String, Double> pesosBase = new HashMap<>();
    public Map<String, Double> radiosBase = new HashMap<>();
    public List<Refugio> refugios = new ArrayList<>();

    public ConfiguracionMod() {
        cargarValoresPorDefecto();
    }

    public void cargarValoresPorDefecto() {
        pesosBase.clear();
        pesosBase.put("CREEPER", 6.0);
        pesosBase.put("ESQUELETO", 4.0);
        pesosBase.put("BRUJA", 4.0);
        pesosBase.put("ARANA", 3.5);
        pesosBase.put("ZOMBI", 3.0);
        pesosBase.put("OTRO", 3.0);
        pesosBase.put("ENDERMAN", 2.0);

        radiosBase.clear();
        radiosBase.put("CREEPER", 5.0);
        radiosBase.put("ESQUELETO", 15.0);
        radiosBase.put("BRUJA", 10.0);
        radiosBase.put("ARANA", 4.0);
        radiosBase.put("ZOMBI", 3.0);
        radiosBase.put("OTRO", 3.0);
        radiosBase.put("ENDERMAN", 3.0);

        if (refugios.isEmpty()) {
            refugios.add(new Refugio("Spawn Inicial", 0, 64, 0));
        }
    }

    public static class Refugio {
        public String nombre;
        public int x, y, z;

        public Refugio() {}
        public Refugio(String nombre, int x, int y, int z) {
            this.nombre = nombre;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }
}