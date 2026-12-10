package com.catgirlclaude.selenium;

import com.catgirlclaude.selenium.config.ConfigManager;
import com.catgirlclaude.selenium.gui.ClickGuiScreen;
import com.catgirlclaude.selenium.module.ModuleManager;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SeleniumClient implements ClientModInitializer {
	public static final String MOD_ID = "selenium";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath(MOD_ID, "main")
	);

	private static KeyMapping openGuiKey;
	private static ModuleManager moduleManager;
	private static ConfigManager configManager;
	private static boolean pendingOpenGui = false;

	@Override
	public void onInitializeClient() {
		moduleManager = new ModuleManager();
		configManager = new ConfigManager(moduleManager);
		configManager.load();

		openGuiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.selenium.open_gui",
				InputConstants.Type.KEYSYM,
				InputConstants.KEY_RSHIFT,
				KEY_CATEGORY
		));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (pendingOpenGui) {
				pendingOpenGui = false;
				if (mc.gui.screen() == null) {
					mc.gui.setScreen(new ClickGuiScreen());
				}
			}

			while (openGuiKey.consumeClick()) {
				if (mc.gui.screen() == null) {
					mc.gui.setScreen(new ClickGuiScreen());
				} else if (mc.gui.screen() instanceof ClickGuiScreen) {
					mc.gui.screen().onClose();
				}
			}

			moduleManager.onTick(mc);
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
				dispatcher.register(ClientCommands.literal("selenium")
						.executes(ctx -> {
							pendingOpenGui = true;
							return Command.SINGLE_SUCCESS;
						})
						.then(ClientCommands.literal("gui")
								.executes(ctx -> {
									pendingOpenGui = true;
									return Command.SINGLE_SUCCESS;
								}))
						.then(ClientCommands.literal("test")
								.executes(ctx -> {
									Minecraft.getInstance().execute(() ->
											moduleManager.getPromisingShovelModule().triggerAlert(Minecraft.getInstance())
									);
									return Command.SINGLE_SUCCESS;
								}))
				)
		);

		LOGGER.info("Selenium initialized for Minecraft 26.2");
	}

	public static ModuleManager getModuleManager() {
		return moduleManager;
	}

	public static ConfigManager getConfigManager() {
		return configManager;
	}

	public static KeyMapping getOpenGuiKeyMapping() {
		return openGuiKey;
	}
}
