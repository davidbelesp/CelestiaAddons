package com.celestiaaddons;

import com.celestiaaddons.smp.data.ScoreboardProcessor;
import com.celestiaaddons.smp.features.BoxRenderer;
import com.celestiaaddons.smp.features.FullBright;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;

public class CelestiaAddonsClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		// Client-side initialization

		registerKeyBindings();
		registerFeatures();
		registerBlockEvents();
		registerCommands();
	}

	// Registers

	private void registerKeyBindings() {
		FullBright.onInitializeClient();
		BoxRenderer.onInitializeClient();
	}

	private void registerFeatures() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ScoreboardProcessor.parseSidebar();
		});
	}

	private void registerBlockEvents() {
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			BoxRenderer.processClick(world, hitResult);
			return InteractionResult.PASS;
		});
	}

	private void registerWorldRenderers() {

	}

	private void registerCommands() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(Commands.literal("caddons")
					.then(Commands.argument("value", StringArgumentType.string())
							.executes(context -> {
								String value = StringArgumentType.getString(context, "value");
								if (value.equals("printdata")) {
									ScoreboardProcessor.printDebugData(context.getSource());
									return Command.SINGLE_SUCCESS;

								}
								return Command.SINGLE_SUCCESS;
							})));
		});
	}


}