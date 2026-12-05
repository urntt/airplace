package com.urntt.airplace.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.urntt.airplace.AirPlaceClient;
import com.urntt.airplace.compat.OneConfigBridge;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The mod's own settings and the configuration mode, persisted as JSON. Every change is written to disk immediately.
 */
public final class AirPlaceConfig implements EditableSettings {
	private static final Logger LOGGER = LoggerFactory.getLogger(AirPlaceClient.MOD_ID);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path path;
	private final Settings settings;

	private AirPlaceConfig(final Path path, final Settings settings) {
		this.path = path;
		this.settings = settings;
	}

	/**
	 * Returns the location of the config file in the Fabric config directory.
	 */
	public static Path defaultPath() {
		return FabricLoader.getInstance().getConfigDir().resolve(AirPlaceClient.MOD_ID + ".json");
	}

	/**
	 * Loads the configuration from {@code path}. A missing file is created with the defaults. A readable file is
	 * rewritten with any settings it lacks. An unreadable file falls back to the defaults and is left untouched
	 * until the next change is saved.
	 */
	public static AirPlaceConfig load(final Path path) {
		if (Files.notExists(path)) {
			AirPlaceConfig config = new AirPlaceConfig(path, new Settings());
			config.save();
			return config;
		}

		Settings settings;
		try {
			settings = GSON.fromJson(Files.readString(path), Settings.class);
		} catch (IOException | JsonParseException e) {
			LOGGER.warn("Failed to read config file {}, using defaults", path, e);
			return new AirPlaceConfig(path, new Settings());
		}

		if (settings == null) {
			settings = new Settings();
		}
		settings.normalize();
		AirPlaceConfig config = new AirPlaceConfig(path, settings);
		config.save();
		return config;
	}

	/**
	 * The mode the player chose, which may name OneConfig even while OneConfig is not installed, or {@code null} until
	 * the player chooses one.
	 */
	public @Nullable ConfigMode storedMode() {
		return this.settings.mode;
	}

	/**
	 * The mode that applies. Until the player chooses one, OneConfig manages the mod while it is available. OneConfig
	 * mode falls back to the custom settings while OneConfig is not available.
	 */
	public ConfigMode effectiveMode() {
		boolean oneConfig = OneConfigBridge.isAvailable();
		ConfigMode mode = this.settings.mode;
		if (mode == null) {
			return oneConfig ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
		}
		return mode == ConfigMode.ONECONFIG && !oneConfig ? ConfigMode.CUSTOM : mode;
	}

	public void setMode(final ConfigMode mode) {
		this.settings.mode = mode;
		this.save();
	}

	/** The settings that apply in the {@linkplain #effectiveMode() effective mode}. */
	public AirPlaceSettings effective() {
		return switch (this.effectiveMode()) {
			case DISABLED -> AirPlaceValues.DISABLED;
			case CUSTOM -> this;
			case ONECONFIG -> OneConfigBridge.settings().orElse(this);
		};
	}

	/**
	 * The settings the toggle key, the mouse wheel, and the reset rules change in the effective mode: none in disabled
	 * mode, OneConfig's in OneConfig mode, and the mod's own otherwise.
	 */
	public Optional<EditableSettings> editable() {
		return switch (this.effectiveMode()) {
			case DISABLED -> Optional.empty();
			case CUSTOM -> Optional.of(this);
			case ONECONFIG -> Optional.of(OneConfigBridge.settings().orElse(this));
		};
	}

	@Override
	public boolean isEnabled() {
		return this.settings.enabled;
	}

	@Override
	public void setEnabled(final boolean enabled) {
		this.settings.enabled = enabled;
		this.save();
	}

	@Override
	public Distances distances() {
		Settings s = this.settings;
		return new Distances(s.distance, s.minDistance, s.maxDistance, s.scrollStep);
	}

	@Override
	public void setDistances(final Distances distances) {
		this.settings.setDistances(distances);
		this.save();
	}

	@Override
	public SceneRules sceneRules() {
		Settings s = this.settings;
		return new SceneRules(s.singleplayerDefault, s.multiplayerDefault, s.resetOnWorldExit, s.resetOnGameExit,
				s.multiplayerMode, s.servers);
	}

	public void setSingleplayerDefault(final boolean singleplayerDefault) {
		this.settings.singleplayerDefault = singleplayerDefault;
		this.save();
	}

	public void setMultiplayerDefault(final boolean multiplayerDefault) {
		this.settings.multiplayerDefault = multiplayerDefault;
		this.save();
	}

	public void setResetOnWorldExit(final boolean resetOnWorldExit) {
		this.settings.resetOnWorldExit = resetOnWorldExit;
		this.save();
	}

	public void setResetOnGameExit(final boolean resetOnGameExit) {
		this.settings.resetOnGameExit = resetOnGameExit;
		this.save();
	}

	public MultiplayerMode multiplayerMode() {
		return this.settings.multiplayerMode;
	}

	public void setMultiplayerMode(final MultiplayerMode multiplayerMode) {
		this.settings.multiplayerMode = multiplayerMode;
		this.save();
	}

	/** The server list used by the whitelist and blacklist modes. */
	public List<String> servers() {
		return List.copyOf(this.settings.servers);
	}

	public void setServers(final List<String> servers) {
		this.settings.servers = new ArrayList<>(servers);
		this.settings.normalize();
		this.save();
	}

	private void save() {
		try {
			Files.createDirectories(this.path.getParent());
			Files.writeString(this.path, GSON.toJson(this.settings));
		} catch (IOException e) {
			LOGGER.error("Failed to write config file {}", this.path, e);
		}
	}

	/**
	 * The serialized form. Field initializers are the defaults, which also apply to keys missing from the file, so a
	 * file from 1.0.0, which has no mode, keeps its settings.
	 */
	private static final class Settings {
		/** The mode the player chose, or {@code null} until then; Gson leaves it out of the file while it is. */
		private @Nullable ConfigMode mode;
		private boolean enabled = AirPlaceValues.DEFAULTS.isEnabled();
		private boolean singleplayerDefault = SceneRules.DEFAULTS.singleplayerDefault();
		private boolean multiplayerDefault = SceneRules.DEFAULTS.multiplayerDefault();
		private boolean resetOnWorldExit = SceneRules.DEFAULTS.resetOnWorldExit();
		private boolean resetOnGameExit = SceneRules.DEFAULTS.resetOnGameExit();
		private MultiplayerMode multiplayerMode = SceneRules.DEFAULTS.multiplayerMode();
		private List<String> servers = new ArrayList<>(SceneRules.DEFAULTS.servers());
		private double distance = Distances.DEFAULTS.distance();
		private double minDistance = Distances.DEFAULTS.minDistance();
		private double maxDistance = Distances.DEFAULTS.maxDistance();
		private double scrollStep = Distances.DEFAULTS.scrollStep();

		/**
		 * Replaces values Gson could not map (unknown multiplayer mode names, a missing list), tidies the server list,
		 * and normalizes the distance settings. An unknown or missing configuration mode stays {@code null}, which
		 * counts as no choice.
		 */
		private void normalize() {
			if (this.multiplayerMode == null) {
				this.multiplayerMode = SceneRules.DEFAULTS.multiplayerMode();
			}
			List<String> entries = new ArrayList<>();
			if (this.servers != null) {
				for (String entry : this.servers) {
					if (entry != null && !entry.isBlank()) {
						entries.add(entry.trim());
					}
				}
			}
			this.servers = entries;
			this.setDistances(new Distances(this.distance, this.minDistance, this.maxDistance, this.scrollStep));
		}

		private void setDistances(final Distances distances) {
			this.distance = distances.distance();
			this.minDistance = distances.minDistance();
			this.maxDistance = distances.maxDistance();
			this.scrollStep = distances.scrollStep();
		}
	}
}
