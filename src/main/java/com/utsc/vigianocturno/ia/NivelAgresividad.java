package com.utsc.vigianocturno.ia;

public enum NivelAgresividad {
    BAJO(0xFF4CAF50),     // Verde
    MEDIO(0xFFFFEB3B),    // Amarillo
    ALTO(0xFFFF9800),     // Naranja
    CRITICO(0xFFF44336);  // Rojo

    public final int colorArgb;

    NivelAgresividad(int colorArgb) {
        this.colorArgb = colorArgb;
    }
}