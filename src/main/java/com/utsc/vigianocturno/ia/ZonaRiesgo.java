package com.utsc.vigianocturno.ia;

public class ZonaRiesgo {
    public final double centroX;
    public final double centroZ;
    public final double peso;
    public final double radioInfluencia;
    public final double radioNucleo;
    public final NivelAgresividad nivel;
    public final boolean esPrediccion;

    public ZonaRiesgo(double centroX, double centroZ, double peso,
                      double radioInfluencia, double radioNucleo,
                      NivelAgresividad nivel, boolean esPrediccion) {
        this.centroX = centroX;
        this.centroZ = centroZ;
        this.peso = peso;
        this.radioInfluencia = radioInfluencia;
        this.radioNucleo = radioNucleo;
        this.nivel = nivel;
        this.esPrediccion = esPrediccion;
    }

    public boolean estaEnNucleo(Celda celda) {
        return celda.distanciaHorizontal(centroX, centroZ) <= radioNucleo;
    }

    public double calcularRecargo(Celda celda) {
        double d = celda.distanciaHorizontal(centroX, centroZ);
        if (d >= radioInfluencia) return 0.0;
        return peso * Math.max(0.0, 1.0 - (d / radioInfluencia));
    }
}