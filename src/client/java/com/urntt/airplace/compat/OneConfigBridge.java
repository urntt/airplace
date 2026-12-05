package com.urntt.airplace.compat;

import com.urntt.airplace.AirPlaceClient;
import com.urntt.airplace.config.EditableSettings;
import java.util.Optional;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/**
 * Connects the mod to its optional OneConfig integration without referencing OneConfig classes. The integration in
 * {@code compat.oneconfig} registers itself here when OneConfig calls its entrypoint, so while OneConfig is not
 * installed nothing is registered and OneConfig mode is unavailable.
 */
public final class OneConfigBridge {
	/** OneConfig's mod id. */
	public static final String MOD_ID = "oneconfig";

	/**
	 * Name of the file OneConfig keeps this mod's settings in. OneConfig keeps its files in the same config directory
	 * as the mod's own {@code airplace.json} and watches them for changes, so its file needs a name of its own.
	 */
	public static final String CONFIG_FILE_NAME = AirPlaceClient.MOD_ID + "-oneconfig.json";

	/*
	 * Ids of the settings' properties in OneConfig's config tree, also their keys in OneConfig's file. OneConfig names a
	 * property after its field, so these match the names of the fields in the OneConfig integration.
	 */

	/** The toggle state, shown as the name bar of the mod's card in OneConfig's mod list. */
	public static final String ENABLED_PROPERTY = "enabled";
	public static final String DISTANCE_PROPERTY = "distance";
	public static final String MIN_DISTANCE_PROPERTY = "minDistance";
	public static final String MAX_DISTANCE_PROPERTY = "maxDistance";
	public static final String SCROLL_STEP_PROPERTY = "scrollStep";

	private static @Nullable Supplier<EditableSettings> settings;
	private static @Nullable Runnable openOneConfig;

	private OneConfigBridge() {
	}

	/**
	 * Called by the OneConfig integration once its settings are registered with OneConfig.
	 *
	 * @param settings the settings OneConfig holds
	 * @param openOneConfig opens OneConfig's screen on this mod's page
	 */
	public static void register(final Supplier<EditableSettings> settings, final Runnable openOneConfig) {
		OneConfigBridge.settings = settings;
		OneConfigBridge.openOneConfig = openOneConfig;
	}

	/** Whether OneConfig is installed and holds this mod's settings. */
	public static boolean isAvailable() {
		return settings != null;
	}

	/** The settings OneConfig holds, if it is available. */
	public static Optional<EditableSettings> settings() {
		return settings != null ? Optional.of(settings.get()) : Optional.empty();
	}

	/** Opens OneConfig's screen on this mod's page, if OneConfig is available. */
	public static void openOneConfig() {
		if (openOneConfig != null) {
			openOneConfig.run();
		}
	}
}
