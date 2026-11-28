package com.utsc.vigianocturno.ia;

import java.util.Collections;
import java.util.List;

public class ResultadoRuta {
    public final List<Celda> celdas;
    public final double costoTotal;
    public final boolean modoEmergencia;
    public final int nodosExplorados;
    public final long tiempoMs;

    public ResultadoRuta(List<Celda> celdas, double costoTotal, boolean modoEmergencia,
                         int nodosExplorados, long tiempoMs) {
        this.celdas = celdas;
        this.costoTotal = costoTotal;
        this.modoEmergencia = modoEmergencia;
        this.nodosExplorados = nodosExplorados;
        this.tiempoMs = tiempoMs;
    }

    public static ResultadoRuta vacia() {
        return new ResultadoRuta(Collections.emptyList(), Double.MAX_VALUE, false, 0, 0);
    }

    public boolean esValida() {
        return celdas != null && !celdas.isEmpty();
    }
}