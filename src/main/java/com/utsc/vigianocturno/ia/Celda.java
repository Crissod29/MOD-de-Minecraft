package com.utsc.vigianocturno.ia;

import java.util.Objects;

public class Celda {
    public final int x;
    public final int y;
    public final int z;

    public Celda(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public double distanciaHorizontal(double ox, double oz) {
        return Math.hypot((this.x + 0.5) - ox, (this.z + 0.5) - oz);
    }

    public double distanciaHorizontal(Celda otra) {
        return Math.hypot(this.x - otra.x, this.z - otra.z);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Celda celda)) return false;
        return x == celda.x && y == celda.y && z == celda.z;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, z);
    }
}