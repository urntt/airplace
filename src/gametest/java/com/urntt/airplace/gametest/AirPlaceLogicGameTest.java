package com.urntt.airplace.gametest;

import static com.urntt.airplace.gametest.GameTestSupport.check;

import com.urntt.airplace.AirPlaceController;
import com.urntt.airplace.AirPlacement;
import com.urntt.airplace.Scene;
import com.urntt.airplace.ServerAddresses;
import com.urntt.airplace.compat.OneConfigBridge;
import com.urntt.airplace.config.AirPlaceConfig;
import com.urntt.airplace.config.AirPlaceValues;
import com.urntt.airplace.config.ConfigMode;
import com.urntt.airplace.config.Distances;
import com.urntt.airplace.config.EditableSettings;
import com.urntt.airplace.config.MultiplayerMode;
import com.urntt.airplace.config.SceneRules;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import org.jspecify.annotations.Nullable;

/**
 * Checks the address matching, the distance rules, the configuration defaults, modes and upgrades, and the
 * controller's rules without a world. Each check uses its own configuration file, so the game's configuration is left
 * alone. Restarting the game is not possible in a game test, so this is also where "reset on game exit" is covered.
 */
@SuppressWarnings("UnstableApiUsage")
public final class AirPlaceLogicGameTest implements FabricClientGameTest {
	private static final Scene SERVER_A = Scene.multiplayer("a.example.com");
	private static final Scene SERVER_B = Scene.multiplayer("b.example.com:25570");
	private static final Scene UNKNOWN_SERVER = Scene.multiplayer(null);

	@Override
	public void runTest(final ClientGameTestContext context) {
		Path directory = createTempDirectory();
		checkAddressMatching();
		checkDistanceRules();
		checkDefaults(directory);
		checkUpgradeFromOlderConfig(directory);
		checkModes(directory);
		checkMultiplayerRules(directory);
		checkDisabledMode(directory);
		checkSettingsWithoutSceneRules();
		checkResetRules(directory);
		GameTestSupport.LOGGER.info("Logic checks passed (OneConfig available: {})", OneConfigBridge.isAvailable());
	}

	private static void checkAddressMatching() {
		checkMatch("mc.example.com", "mc.example.com", true);
		checkMatch("MC.Example.com", "mc.example.COM:25565", true);
		checkMatch("mc.example.com", "mc.example.com:25566", true);
		checkMatch("mc.example.com:25565", "mc.example.com", true);
		checkMatch("mc.example.com:25566", "mc.example.com", false);
		checkMatch("mc.example.com", "play.example.com", false);
		checkMatch("  mc.example.com  ", "mc.example.com", true);
		checkMatch("192.168.1.5", "192.168.1.5:51234", true);
		checkMatch("[::1]:25565", "[::1]", true);
		checkMatch("::1", "[::1]:25570", true);
		checkMatch("bücher.example", "xn--bcher-kva.example", true);
		checkMatch("localhost", "localhost:41234", true);

		for (String valid : List.of("mc.example.com:25566", "localhost", "192.168.1.5", "[::1]:25565", "bücher.example")) {
			check(ServerAddresses.isValid(valid), "'" + valid + "' should be valid");
		}
		for (String invalid : List.of("", "   ", "mc.example.com:abc", "mc.example.com:99999", "[::1", "mc example.com",
				"not a host:port:x")) {
			check(!ServerAddresses.isValid(invalid), "'" + invalid + "' should be invalid");
		}
	}

	private static void checkMatch(final String entry, final String address, final boolean expected) {
		check(ServerAddresses.matches(entry, address) == expected,
				"'" + entry + "' should " + (expected ? "" : "not ") + "match '" + address + "'");
	}

	/**
	 * Checks the rules every holder of the distance settings shares: the mod's own configuration and OneConfig's.
	 */
	private static void checkDistanceRules() {
		Distances defaults = Distances.DEFAULTS;
		check(defaults.equals(new Distances(3.0, 0.0, 4.5, 0.1)), "the distance defaults should be 3.00, 0.00, 4.50 and 0.10");

		Distances distances = defaults;
		for (int notch = 0; notch < 7; notch++) {
			distances = distances.scrolled(1);
		}
		check(distances.distance() == 3.7, "seven 0.10 steps from 3.00 should reach exactly 3.70, got " + distances.distance());
		check(AirPlacement.format(distances.distance()).equals("3.70"), "the distance should be shown with two decimals");
		check(defaults.withDistance(4.51).distance() == 4.5, "the distance should stop at the maximum");
		check(defaults.withDistance(-1.0).distance() == 0.0, "the distance should stop at the minimum");
		check(defaults.withDistance(Double.NaN).distance() == 3.0, "a distance that is not a number should fall back to the default");
		check(defaults.withDistance(9.876).withMaxDistance(12).maxDistance() == Distances.DISTANCE_LIMIT,
				"the maximum distance should be capped at the limit");

		Distances lowered = defaults.withDistance(4.0).withMaxDistance(3.5);
		check(lowered.distance() == 3.5, "lowering the maximum should pull the distance down");
		Distances raised = lowered.withMinDistance(3.75);
		check(raised.maxDistance() == 3.75 && raised.distance() == 3.75, "raising the minimum should push the maximum and the distance up");
		check(defaults.withMaxDistance(2.0).withMinDistance(1.0).withMaxDistance(0.5).minDistance() == 0.5,
				"lowering the maximum below the minimum should lower the minimum");
		check(defaults.withMinDistance(Distances.DISTANCE_LIMIT + 1.0).minDistance() == Distances.DISTANCE_LIMIT,
				"the minimum distance should be capped at the limit");

		check(defaults.withScrollStep(2.0).scrollStep() == Distances.MAX_SCROLL_STEP, "the scroll step should be capped");
		check(defaults.withScrollStep(0).scrollStep() == Distances.MIN_SCROLL_STEP, "a scroll step of zero should be raised to the smallest step");
		check(defaults.withScrollStep(0.254).scrollStep() == 0.25, "the scroll step should be rounded to two decimals");
		check(new Distances(3.1F, 0.0F, 4.5F, 0.1F).equals(new Distances(3.1, 0.0, 4.5, 0.1)),
				"float values, as OneConfig stores them, should round to the same distances");
	}

	private static void checkDefaults(final Path directory) {
		AirPlaceConfig config = AirPlaceConfig.load(directory.resolve("defaults.json"));
		check(AirPlaceValues.copyOf(config).equals(AirPlaceValues.DEFAULTS), "the defaults should be "
				+ AirPlaceValues.DEFAULTS + ", got " + AirPlaceValues.copyOf(config));
		check(config.isEnabled(), "air placement should be enabled by default");
		check(config.sceneRules().equals(new SceneRules(true, true, false, false, MultiplayerMode.DISABLED, List.of())),
				"both scene defaults should be on, nothing reset, and every server ruled out by default");
		check(config.storedMode() == null, "no mode should be chosen by default");
		check(!AirPlaceValues.ONECONFIG_DEFAULTS.isEnabled() && AirPlaceValues.ONECONFIG_DEFAULTS.sceneRules() == null,
				"OneConfig's settings should start off and without scene rules");
		check(AirPlaceValues.ONECONFIG_DEFAULTS.distances().equals(Distances.DEFAULTS),
				"OneConfig's distances should have the same defaults");
		check(Files.exists(directory.resolve("defaults.json")), "a missing config file should be created");
	}

	/**
	 * A file written by 1.0.0, which had no configuration mode, keeps its settings and counts as no choice. Values Gson
	 * cannot map or that are out of range are repaired.
	 */
	private static void checkUpgradeFromOlderConfig(final Path directory) {
		Path path = directory.resolve("upgrade-1.0.0.json");
		write(path, "{\"enabled\": false, \"resetOnWorldExit\": true, \"multiplayerMode\": \"bogus\","
				+ " \"servers\": [\" a.example.com \", \"\"], \"distance\": 9.876, \"minDistance\": 6, \"maxDistance\": 12,"
				+ " \"scrollStep\": 0}");

		AirPlaceConfig config = AirPlaceConfig.load(path);
		check(config.storedMode() == null, "a file without a mode should count as no choice");
		check(!config.isEnabled() && config.sceneRules().resetOnWorldExit(), "existing settings should be kept");
		check(config.multiplayerMode() == MultiplayerMode.DISABLED, "an unknown multiplayer mode should fall back to disabled");
		check(config.servers().equals(List.of("a.example.com")), "entries should be trimmed and blanks dropped");
		check(config.distances().equals(new Distances(9.88, 6, Distances.DISTANCE_LIMIT, Distances.MIN_SCROLL_STEP)),
				"distance settings should be repaired, got " + config.distances());
		check(read(path).contains("\"singleplayerDefault\""), "missing settings should be written to the file");
		check(!read(path).contains("\"mode\""), "no mode should be written until one is chosen");
	}

	private static void checkModes(final Path directory) {
		Path path = directory.resolve("modes.json");
		AirPlaceConfig config = AirPlaceConfig.load(path);
		ConfigMode unchosen = OneConfigBridge.isAvailable() ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
		check(config.effectiveMode() == unchosen, "without a choice, " + unchosen + " mode should apply");

		config.setMode(ConfigMode.ONECONFIG);
		AirPlaceConfig reloaded = AirPlaceConfig.load(path);
		check(reloaded.storedMode() == ConfigMode.ONECONFIG, "OneConfig mode should be saved");
		ConfigMode expected = OneConfigBridge.isAvailable() ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
		check(reloaded.effectiveMode() == expected, "a stored OneConfig mode should apply as " + expected);
		if (!OneConfigBridge.isAvailable()) {
			check(reloaded.effective() == reloaded && reloaded.editable().orElseThrow() == reloaded,
					"without OneConfig, OneConfig mode should use the custom settings");
		}

		config.setMode(ConfigMode.CUSTOM);
		check(config.effective() == config && config.editable().orElseThrow() == config,
				"custom mode should use and change the mod's own settings");
	}

	private static void checkMultiplayerRules(final Path directory) {
		AirPlaceConfig config = AirPlaceConfig.load(directory.resolve("rules.json"));
		config.setMode(ConfigMode.CUSTOM);
		AirPlaceController controller = new AirPlaceController(config::effective, config::editable);

		check(!controller.isActive(), "nothing should be active outside a world");
		controller.onJoin(Scene.SINGLEPLAYER);
		check(controller.isActive(), "singleplayer should always be allowed");

		controller.onJoin(SERVER_A);
		check(!controller.isAllowed(), "the disabled multiplayer mode should rule out every server");
		check(controller.toggle() == AirPlaceController.ToggleResult.BLOCKED, "toggling should be blocked");
		check(config.isEnabled(), "a blocked toggle should leave the state unchanged");

		config.setServers(List.of("a.example.com"));
		config.setMultiplayerMode(MultiplayerMode.WHITELIST);
		check(controller.isActive(), "a whitelisted server should be allowed");
		controller.onJoin(SERVER_B);
		check(!controller.isAllowed(), "a server missing from the whitelist should be ruled out");
		controller.onJoin(UNKNOWN_SERVER);
		check(!controller.isAllowed(), "an unknown address should not count as whitelisted");

		config.setMultiplayerMode(MultiplayerMode.BLACKLIST);
		check(controller.isAllowed(), "an unknown address should not count as blacklisted");
		controller.onJoin(SERVER_B);
		check(controller.isAllowed(), "a server missing from the blacklist should be allowed");
		controller.onJoin(SERVER_A);
		check(!controller.isAllowed(), "a blacklisted server should be ruled out");

		controller.onDisconnect();
		check(!controller.isActive(), "nothing should be active after disconnecting");
	}

	private static void checkDisabledMode(final Path directory) {
		AirPlaceConfig config = AirPlaceConfig.load(directory.resolve("disabled.json"));
		config.setMode(ConfigMode.DISABLED);
		AirPlaceController controller = new AirPlaceController(config::effective, config::editable);
		controller.onJoin(Scene.SINGLEPLAYER);

		check(config.effective().equals(AirPlaceValues.DISABLED), "disabled mode should apply the disabled values");
		check(config.editable().isEmpty(), "nothing should be editable in disabled mode");
		check(!controller.isActive(), "air placement should be off in disabled mode");
		check(controller.toggle() == AirPlaceController.ToggleResult.UNAVAILABLE, "toggling should be unavailable");
		check(config.isEnabled(), "the custom state should be left alone in disabled mode");
	}

	/**
	 * Settings without scene rules, which OneConfig's are, allow every server and are never reset.
	 */
	private static void checkSettingsWithoutSceneRules() {
		MemorySettings settings = new MemorySettings();
		AirPlaceController controller = new AirPlaceController(() -> settings, () -> Optional.of(settings));

		controller.onJoin(SERVER_A);
		check(!controller.isActive(), "air placement should start off");
		check(controller.toggle() == AirPlaceController.ToggleResult.ON, "the toggle should work on any server");
		check(controller.isActive(), "air placement should be active on any server once on");
		controller.onDisconnect();
		controller.onJoin(UNKNOWN_SERVER);
		check(controller.isActive(), "even an unknown server should be allowed");
		controller.onDisconnect();
		controller.onJoin(Scene.SINGLEPLAYER);
		check(settings.isEnabled(), "nothing should be reset without scene rules");
	}

	private static void checkResetRules(final Path directory) {
		AirPlaceConfig config = AirPlaceConfig.load(directory.resolve("reset.json"));
		config.setMode(ConfigMode.CUSTOM);
		config.setResetOnGameExit(true);
		config.setEnabled(false);

		// A fresh controller stands for a game that has just started.
		AirPlaceController controller = new AirPlaceController(config::effective, config::editable);
		controller.onJoin(SERVER_A);
		check(!config.isEnabled(), "a ruled-out server should not apply the game exit reset");
		controller.onDisconnect();
		controller.onJoin(Scene.SINGLEPLAYER);
		check(config.isEnabled(), "the first allowed world after starting should restore the default");
		controller.onDisconnect();
		config.setEnabled(false);
		controller.onJoin(Scene.SINGLEPLAYER);
		check(!config.isEnabled(), "later worlds should keep the state without reset on world exit");
		controller.onDisconnect();

		config.setResetOnWorldExit(true);
		controller.onJoin(Scene.SINGLEPLAYER);
		check(config.isEnabled(), "reset on world exit should restore the singleplayer default");
		controller.onDisconnect();

		config.setMultiplayerMode(MultiplayerMode.WHITELIST);
		config.setServers(List.of("a.example.com"));
		config.setMultiplayerDefault(false);
		controller.onJoin(SERVER_A);
		check(!config.isEnabled(), "an allowed server should restore the server default");
		controller.onDisconnect();
	}

	private static Path createTempDirectory() {
		try {
			return Files.createTempDirectory("airplace-gametest");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void write(final Path path, final String content) {
		try {
			Files.writeString(path, content);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static String read(final Path path) {
		try {
			return Files.readString(path);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Editable settings without scene rules, held in memory, as OneConfig's are. */
	private static final class MemorySettings implements EditableSettings {
		private boolean enabled = AirPlaceValues.ONECONFIG_DEFAULTS.isEnabled();
		private Distances distances = AirPlaceValues.ONECONFIG_DEFAULTS.distances();

		@Override
		public boolean isEnabled() {
			return this.enabled;
		}

		@Override
		public void setEnabled(final boolean enabled) {
			this.enabled = enabled;
		}

		@Override
		public Distances distances() {
			return this.distances;
		}

		@Override
		public void setDistances(final Distances distances) {
			this.distances = distances;
		}

		@Override
		public @Nullable SceneRules sceneRules() {
			return null;
		}
	}
}
