package com.urntt.airplace;

import com.mojang.blaze3d.platform.InputConstants;
import com.urntt.airplace.config.AirPlaceConfig;
import com.urntt.airplace.config.AirPlaceConfigScreen;
import com.urntt.airplace.config.SettingKeys;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class AirPlaceClient implements ClientModInitializer {
	public static final String MOD_ID = "airplace";
	public static final String MODIFIER_KEY_NAME = "key.airplace.modifier";
	public static final String TOGGLE_KEY_NAME = "key.airplace.toggle";
	public static final String OPEN_SETTINGS_KEY_NAME = "key.airplace.open_settings";

	/** Name of the feature in the toggle message, shared with the configuration screen. */
	public static final Component FEATURE_NAME = Component.translatable(SettingKeys.ENABLED);
	/** Action bar message shown when the toggle key is pressed on a server the multiplayer rules rule out. */
	public static final Component BLOCKED_MESSAGE = Component.translatable("message.airplace.blocked");
	/** Action bar message shown when the toggle key is pressed while disabled mode is selected. */
	public static final Component UNAVAILABLE_MESSAGE = Component.translatable("message.airplace.unavailable");

	private static AirPlaceConfig config;
	private static AirPlaceController controller;
	private static KeyMapping modifierKey;

	@Override
	public void onInitializeClient() {
		config = AirPlaceConfig.load(AirPlaceConfig.defaultPath());
		controller = new AirPlaceController(config::effective, config::editable);

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "general"));
		modifierKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(MODIFIER_KEY_NAME, InputConstants.KEY_R, category));
		KeyMapping toggleKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(TOGGLE_KEY_NAME, InputConstants.UNKNOWN.getValue(), category));
		KeyMapping openSettingsKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(OPEN_SETTINGS_KEY_NAME, InputConstants.UNKNOWN.getValue(), category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleKey.consumeClick()) {
				toggle(client);
			}
			while (openSettingsKey.consumeClick()) {
				AirPlaceConfigScreen.open(client);
			}
		});

		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> controller.onJoin(Scene.of(client)));
		// The disconnect event may arrive on the network thread; the controller is only used on the client thread.
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(controller::onDisconnect));

		LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context, hitResult) -> AirPlacement.extractOutline(context));
	}

	public static AirPlaceConfig config() {
		return config;
	}

	public static AirPlaceController controller() {
		return controller;
	}

	/** The key held to turn the Air Place mode on. */
	public static KeyMapping modifierKey() {
		return modifierKey;
	}

	/**
	 * Flips the toggle state in the settings of the configuration mode and shows the outcome on the action bar.
	 */
	private static void toggle(final Minecraft client) {
		Component message = switch (controller.toggle()) {
			case ON -> CommonComponents.optionStatus(FEATURE_NAME, true);
			case OFF -> CommonComponents.optionStatus(FEATURE_NAME, false);
			case BLOCKED -> BLOCKED_MESSAGE;
			case UNAVAILABLE -> UNAVAILABLE_MESSAGE;
		};
		if (client.player != null) {
			client.player.sendOverlayMessage(message);
		}
	}
}
