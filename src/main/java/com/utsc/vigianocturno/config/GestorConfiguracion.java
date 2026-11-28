package com.utsc.vigianocturno.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.file.Path;

public class GestorConfiguracion {
    private static final Logger LOGGER = LoggerFactory.getLogger("VigíaNocturno");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final File archivoConfig;
    private ConfiguracionMod config;

    public GestorConfiguracion(Path directorioConfig) {
        this.archivoConfig = directorioConfig.resolve("vigia_nocturno.json").toFile();
        recargar();
    }

    public void recargar() {
        if (!archivoConfig.exists()) {
            LOGGER.warn("[CP-11] Archivo JSON no encontrado. Creando configuración inicial en {}", archivoConfig.getPath());
            this.config = new ConfiguracionMod();
            guardar();
            return;
        }
        try (FileReader reader = new FileReader(archivoConfig)) {
            ConfiguracionMod leida = GSON.fromJson(reader, ConfiguracionMod.class);
            if (leida == null || leida.pesosBase == null || leida.radiosBase == null || leida.maxNodosAStar <= 0) {
                throw new IllegalStateException("Campos inválidos o nulos en JSON");
            }
            this.config = leida;
            LOGGER.info("Configuración de Vigía Nocturno cargada correctamente.");
        } catch (Exception e) {
            LOGGER.error("[CP-11] JSON inválido ({}). Usando valores iniciales por defecto.", e.getMessage());
            this.config = new ConfiguracionMod();
        }
    }

    public void guardar() {
        try {
            archivoConfig.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(archivoConfig)) {
                GSON.toJson(this.config, writer);
            }
        } catch (Exception e) {
            LOGGER.error("No se pudo guardar vigia_nocturno.json: {}", e.getMessage());
        }
    }

    public ConfiguracionMod getConfig() {
        return config;
    }
}