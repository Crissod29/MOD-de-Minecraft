package com.utsc.vigianocturno.ia;

public class DatosMob {
    public final int id;
    public final TipoMob tipo;
    public final double x;
    public final double y;
    public final double z;
    public final double vx; // bloques por tick
    public final double vz;
    public final boolean sigueJugador;
    public final boolean lineaDeVista;

    public DatosMob(int id, TipoMob tipo, double x, double y, double z,
                    double vx, double vz, boolean sigueJugador, boolean lineaDeVista) {
        this.id = id;
        this.tipo = tipo;
        this.x = x;
        this.y = y;
        this.z = z;
        this.vx = vx;
        this.vz = vz;
        this.sigueJugador = sigueJugador;
        this.lineaDeVista = lineaDeVista;
    }
}