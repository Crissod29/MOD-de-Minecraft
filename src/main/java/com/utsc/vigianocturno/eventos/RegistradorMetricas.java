package com.utsc.vigianocturno.eventos;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.FileWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class RegistradorMetricas {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path archivoSalida;

    public int encuentrosCercanos = 0;
    public float danioRecibidoTotal = 0f;
    public final List<Long> tiemposCalculoMs = new ArrayList<>();

    public RegistradorMetricas(Path directorioConfig) {
        this.archivoSalida = directorioConfig.resolve("vigia_nocturno_metricas.json");
    }

    public void registrarTiempo(long ms) {
        tiemposCalculoMs.add(ms);
    }

    public void guardar() {
        try (FileWriter fw = new FileWriter(archivoSalida.toFile())) {
            GSON.toJson(this, fw);
        } catch (Exception ignored) {}
    }
}