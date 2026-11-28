package com.utsc.vigianocturno;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.utsc.vigianocturno.config.ConfiguracionMod;
import com.utsc.vigianocturno.config.GestorConfiguracion;
import com.utsc.vigianocturno.eventos.GestorEventos;
import com.utsc.vigianocturno.eventos.RegistradorMetricas;
import com.utsc.vigianocturno.ia.Celda;
import com.utsc.vigianocturno.ui.MinimapaHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;

import java.nio.file.Path;

public class VigiaNocturnoClient implements ClientModInitializer {

    private GestorConfiguracion gestorConfig;
    private GestorEventos gestorEventos;
    private RegistradorMetricas metricas;
    private MinimapaHud minimapaHud;

    @Override
    public void onInitializeClient() {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        this.gestorConfig = new GestorConfiguracion(configDir);
        this.gestorEventos = new GestorEventos();
        this.metricas = new RegistradorMetricas(configDir);
        this.minimapaHud = new MinimapaHud();

        ClientTickEvents.END_CLIENT_TICK.register(client ->
                gestorEventos.onClientTick(client, gestorConfig.getConfig(), metricas)
        );

        HudRenderCallback.EVENT.register((drawContext, renderTickCounter) ->
                minimapaHud.render(drawContext, gestorEventos)
        );

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("vigia")
                    .then(ClientCommandManager.literal("destino")
                            .then(ClientCommandManager.argument("x", IntegerArgumentType.integer())
                                    .then(ClientCommandManager.argument("y", IntegerArgumentType.integer())
                                            .then(ClientCommandManager.argument("z", IntegerArgumentType.integer())
                                                    .executes(ctx -> {
                                                        int x = IntegerArgumentType.getInteger(ctx, "x");
                                                        int y = IntegerArgumentType.getInteger(ctx, "y");
                                                        int z = IntegerArgumentType.getInteger(ctx, "z");
                                                        gestorEventos.setDestino(new Celda(x, y, z));
                                                        ctx.getSource().sendFeedback(Text.literal("§b[Vigía] Destino fijado en " + x + ", " + y + ", " + z));
                                                        return 1;
                                                    })))))
                    .then(ClientCommandManager.literal("refugio")
                            .executes(ctx -> {
                                var p = ctx.getSource().getPlayer();
                                gestorConfig.getConfig().refugios.add(
                                        new ConfiguracionMod.Refugio("Refugio", p.getBlockX(), p.getBlockY(), p.getBlockZ()));
                                gestorConfig.guardar();
                                ctx.getSource().sendFeedback(Text.literal("§a[Vigía] Refugio guardado en tu posición actual."));
                                return 1;
                            }))
                    .then(ClientCommandManager.literal("recargar")
                            .executes(ctx -> {
                                gestorConfig.recargar();
                                ctx.getSource().sendFeedback(Text.literal("§e[Vigía] Configuración JSON recargada."));
                                return 1;
                            }))
                    .then(ClientCommandManager.literal("metricas")
                            .executes(ctx -> {
                                metricas.guardar();
                                ctx.getSource().sendFeedback(Text.literal("§a[Vigía] Métricas exportadas a config/vigia_nocturno_metricas.json"));
                                return 1;
                            }))
            );
        });
    }
}