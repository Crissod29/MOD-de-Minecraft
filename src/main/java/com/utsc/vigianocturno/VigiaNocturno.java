package com.utsc.vigianocturno;

import com.utsc.vigianocturno.dron.GestorDronAtaque;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VigiaNocturno implements ModInitializer {
	public static final String MOD_ID = "vigia-nocturno";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final GestorDronAtaque GESTOR_DRON = new GestorDronAtaque();

	@Override
	public void onInitialize() {
		LOGGER.info("Inicializando Vigía Nocturno...");

		ServerTickEvents.END_SERVER_TICK.register(GESTOR_DRON::onServerTick);

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(CommandManager.literal("attack")
					.then(CommandManager.literal("on")
							.executes(ctx -> {
								if (ctx.getSource().getEntity() instanceof ServerPlayerEntity player) {
									GESTOR_DRON.activar(player);
									return 1;
								}
								ctx.getSource().sendFeedback(() -> Text.literal("§cSolo un jugador puede desplegar el dron."), false);
								return 0;
							}))
					.then(CommandManager.literal("of")
							.executes(ctx -> {
								if (ctx.getSource().getEntity() instanceof ServerPlayerEntity player) {
									GESTOR_DRON.desactivar(player);
									return 1;
								}
								ctx.getSource().sendFeedback(() -> Text.literal("§cSolo un jugador puede retirar el dron."), false);
								return 0;
							}))
					.executes(ctx -> {
						if (ctx.getSource().getEntity() instanceof ServerPlayerEntity player) {
							GESTOR_DRON.alternar(player);
							return 1;
						}
						ctx.getSource().sendFeedback(() -> Text.literal("§cSolo un jugador puede desplegar el dron."), false);
						return 0;
					})
			);
		});
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}