package com.utsc.vigianocturno.ia;

import java.util.*;

public class PlanificadorAStar {

    private static final int[][] DIRECCIONES = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
    };

    private static class Nodo implements Comparable<Nodo> {
        final Celda celda;
        final Nodo padre;
        final double g;
        final double f;

        Nodo(Celda celda, Nodo padre, double g, double h) {
            this.celda = celda;
            this.padre = padre;
            this.g = g;
            this.f = g + h;
        }

        @Override
        public int compareTo(Nodo o) {
            return Double.compare(this.f, o.f);
        }
    }

    public ResultadoRuta calcularRuta(MapaLocal mapa, Celda origenRaw, Celda destinoRaw,
                                      List<ZonaRiesgo> zonas, int maxNodos, boolean modoEmergencia) {
        long inicioNs = System.nanoTime();

        MapaLocal.InfoCelda infoOrigen = mapa.obtener(origenRaw.x, origenRaw.z);
        if (infoOrigen == null) {
            return ResultadoRuta.vacia();
        }
        Celda origen = infoOrigen.celda;

        Celda meta = destinoRaw;
        MapaLocal.InfoCelda infoDestino = mapa.obtener(destinoRaw.x, destinoRaw.z);
        if (infoDestino == null) {
            meta = mapa.buscarCeldaBordeMasCercana(destinoRaw);
            if (meta == null) return ResultadoRuta.vacia();
        } else {
            meta = infoDestino.celda;
        }

        PriorityQueue<Nodo> abiertos = new PriorityQueue<>();
        Map<Celda, Double> mejorG = new HashMap<>();
        Set<Celda> cerrados = new HashSet<>();

        abiertos.add(new Nodo(origen, null, 0.0, origen.distanciaHorizontal(meta)));
        mejorG.put(origen, 0.0);

        int explorados = 0;
        Nodo mejorParcial = null;
        double mejorHeuristicaParcial = Double.MAX_VALUE;

        while (!abiertos.isEmpty() && explorados < maxNodos) {
            Nodo actual = abiertos.poll();
            if (!cerrados.add(actual.celda)) continue;
            explorados++;

            double hActual = actual.celda.distanciaHorizontal(meta);
            if (hActual < mejorHeuristicaParcial) {
                mejorHeuristicaParcial = hActual;
                mejorParcial = actual;
            }

            if (actual.celda.equals(meta)) {
                long ms = (System.nanoTime() - inicioNs) / 1_000_000;
                return new ResultadoRuta(reconstruir(actual), actual.g, modoEmergencia, explorados, ms);
            }

            for (int[] dir : DIRECCIONES) {
                int nx = actual.celda.x + dir[0];
                int nz = actual.celda.z + dir[1];
                MapaLocal.InfoCelda infoVecino = mapa.obtener(nx, nz);
                if (infoVecino == null) continue;

                Celda vecino = infoVecino.celda;
                if (cerrados.contains(vecino)) continue;

                int dy = vecino.y - actual.celda.y;
                if (dy > 1 || dy < -3) continue;

                if (dir[0] != 0 && dir[1] != 0) {
                    if (mapa.obtener(actual.celda.x + dir[0], actual.celda.z) == null ||
                            mapa.obtener(actual.celda.x, actual.celda.z + dir[1]) == null) {
                        continue;
                    }
                }

                double penalizacionNucleo = 0.0;
                boolean bloqueadoPorNucleo = false;
                for (ZonaRiesgo z : zonas) {
                    if (!z.esPrediccion && z.estaEnNucleo(vecino)) {
                        if (!modoEmergencia) {
                            bloqueadoPorNucleo = true;
                            break;
                        } else {
                            penalizacionNucleo += 25.0;
                        }
                    }
                }
                if (bloqueadoPorNucleo) continue;

                double L = (dir[0] != 0 && dir[1] != 0) ? Math.sqrt(2.0) : 1.0;
                double sumaRiesgo = 0.0;
                for (ZonaRiesgo z : zonas) {
                    sumaRiesgo += z.calcularRecargo(vecino);
                }

                double costoPaso = L * (1.0 + infoVecino.recargoTerreno + sumaRiesgo + penalizacionNucleo);
                double nuevoG = actual.g + costoPaso;

                if (nuevoG < mejorG.getOrDefault(vecino, Double.MAX_VALUE)) {
                    mejorG.put(vecino, nuevoG);
                    double h = vecino.distanciaHorizontal(meta);
                    abiertos.add(new Nodo(vecino, actual, nuevoG, h));
                }
            }
        }

        long ms = (System.nanoTime() - inicioNs) / 1_000_000;
        if (modoEmergencia && mejorParcial != null && mejorParcial.padre != null) {
            return new ResultadoRuta(reconstruir(mejorParcial), mejorParcial.g, true, explorados, ms);
        }
        return ResultadoRuta.vacia();
    }

    private List<Celda> reconstruir(Nodo meta) {
        LinkedList<Celda> camino = new LinkedList<>();
        Nodo curr = meta;
        while (curr != null) {
            camino.addFirst(curr.celda);
            curr = curr.padre;
        }
        return camino;
    }
}