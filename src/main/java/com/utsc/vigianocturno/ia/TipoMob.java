package com.utsc.vigianocturno.ia;

public enum TipoMob {
    CREEPER(false),
    ESQUELETO(true),
    BRUJA(true),
    ARANA(false),
    ZOMBI(false),
    ENDERMAN(false),
    OTRO(false);

    public final boolean esTirador;

    TipoMob(boolean esTirador) {
        this.esTirador = esTirador;
    }
}