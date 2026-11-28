package com.utsc.vigianocturno.ia;

import java.util.HashMap;
import java.util.Map;

public class MapaLocal {
    public final int minX, maxX, minZ, maxZ;
    private final Map<Long, InfoCelda> celdas = new HashMap<>();

    public static class InfoCelda {
        public final Celda celda;
        public final double recargoTerreno;

        public InfoCelda(Celda celda, double recargoTerreno) {
            this.celda = celda;
            this.recargoTerreno = recargoTerreno;
        }
    }

    public MapaLocal(int minX, int maxX, int minZ, int maxZ) {
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;
    }

    private long clave(int x, int z) {
        return (((long) x) << 32) ^ (z & 0xffffffffL);
    }

    public void registrarTransitable(int x, int y, int z, double recargoTerreno) {
        celdas.put(clave(x, z), new InfoCelda(new Celda(x, y, z), recargoTerreno));
    }

    public InfoCelda obtener(int x, int z) {
        return celdas.get(clave(x, z));
    }

    public boolean estaEnBorde(Celda c) {
        return c.x <= minX + 1 || c.x >= maxX - 1 || c.z <= minZ + 1 || c.z >= maxZ - 1;
    }

    public Celda buscarCeldaBordeMasCercana(Celda destinoLejano) {
        Celda mejor = null;
        double mejorDist = Double.MAX_VALUE;
        for (InfoCelda info : celdas.values()) {
            if (estaEnBorde(info.celda)) {
                double d = info.celda.distanciaHorizontal(destinoLejano);
                if (d < mejorDist) {
                    mejorDist = d;
                    mejor = info.celda;
                }
            }
        }
        return mejor;
    }
}