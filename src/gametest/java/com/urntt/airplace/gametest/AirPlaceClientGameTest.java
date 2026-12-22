package com.urntt.airplace.gametest;

import static com.urntt.airplace.gametest.GameTestSupport.SERVER_ANSWER_TICKS;
import static com.urntt.airplace.gametest.GameTestSupport.airTarget;
import static com.urntt.airplace.gametest.GameTestSupport.bindKey;
import static com.urntt.airplace.gametest.GameTestSupport.check;
import static com.urntt.airplace.gametest.GameTestSupport.checkPlaced;
import static com.urntt.airplace.gametest.GameTestSupport.configure;
import static com.urntt.airplace.gametest.GameTestSupport.distance;
import static com.urntt.airplace.gametest.GameTestSupport.effective;
import static com.urntt.airplace.gametest.GameTestSupport.expectedTarget;
import static com.urntt.airplace.gametest.GameTestSupport.isEnabled;
import static com.urntt.airplace.gametest.GameTestSupport.loadSavedConfig;
import static com.urntt.airplace.gametest.GameTestSupport.modifierKey;
import static com.urntt.airplace.gametest.GameTestSupport.outlinePos;
import static com.urntt.airplace.gametest.GameTestSupport.placedBlocks;
import static com.urntt.airplace.gametest.GameTestSupport.prepareWorld;
import static com.urntt.airplace.gametest.GameTestSupport.selectMode;
import static com.urntt.airplace.gametest.GameTestSupport.unbindKey;
import static com.urntt.airplace.gametest.GameTestSupport.use;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.urntt.airplace.AirPlaceClient;
import com.urntt.airplace.compat.OneConfigBridge;
import com.urntt.airplace.config.AirPlaceConfigScreen;
import com.urntt.airplace.config.AirPlaceValues;
import com.urntt.airplace.config.ConfigMode;
import com.urntt.airplace.config.Distances;
import com.urntt.airplace.gametest.mixin.MinecraftInvoker;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Checks air placement, the distance adjustment, the toggle key in each configuration mode, the "open settings" key,
 * and the reset on world exit in singleplayer worlds.
 */
@SuppressWarnings("UnstableApiUsage")
public final class AirPlaceClientGameTest implements FabricClientGameTest {
	/** View directions (yaw) with nothing in reach, one for each check that places a block. */
	private static final float SOUTH = 0.0F;
	private static final float WEST = 90.0F;
	private static final float NORTH = 180.0F;
	private static final float EAST = -90.0F;
	private static final float SOUTH_WEST = 45.0F;
	private static final float SOUTH_EAST = -45.0F;
	private static final float NORTH_WEST = 135.0F;
	private static final float NORTH_EAST = -135.0F;
	/** A placement distance vanilla servers reject: the target block is more than 5.5 blocks from the eyes. */
	private static final double OUT_OF_RANGE_DISTANCE = 7.0;
	/** Placement distance in the obstruction check, and the distance from the eyes' block to the wall in front of it. */
	private static final double OBSTRUCTED_DISTANCE = 4.0;
	private static final int WALL_DISTANCE = 3;

	/** Ticks vanilla waits between two item uses while the use key is held. */
	private static final int USE_DELAY = 4;

	/** Ticks OneConfig's mod list gets to finish its opening animation before the screenshot. */
	private static final int ONECONFIG_OPEN_TICKS = 20;
	/** Ticks OneConfig gets to save a change to its file. */
	private static final int ONECONFIG_SAVE_TICKS = 100;
	/**
	 * OneConfig draws the name bar of an enabled mod's card in its blue, about (50, 81, 255). A pixel counts as that
	 * blue when its blue channel is above the first value and exceeds its red one by more than the second.
	 */
	private static final int ONECONFIG_BLUE_MIN = 200;
	private static final int ONECONFIG_BLUE_OVER_RED_MIN = 150;
	/**
	 * OneConfig draws the name bar of a disabled mod's card in grey, about (51, 59, 71). A pixel counts as that grey
	 * when its blue and red channels differ by less than the first value and its blue channel is below the second.
	 */
	private static final int GREY_BLUE_RED_DIFFERENCE_MAX = 40;
	private static final int GREY_BLUE_MAX = 120;
	/** Smallest share of OneConfig's mod list that must turn from blue to grey. The name bar covers about 0.65% of it. */
	private static final double NAME_BAR_SHARE_MIN = 0.003;

	@Override
	public void runTest(final ClientGameTestContext context) {
		KeyMapping modifierKey = modifierKey();
		// The run directory is deleted before each run, so these are the defaults of a fresh installation.
		check(modifierKey.getDefaultKey().equals(InputConstants.getKey("key.keyboard.r")), "the modifier key should default to R");
		check(context.computeOnClient(client -> modifierKey.isDefault()), "the modifier key should be bound to its default");
		check(distance(context) == 3.0, "the placement distance should default to 3.00");
		selectMode(context, ConfigMode.CUSTOM);

		KeyMapping toggleKey = bindKey(context, AirPlaceClient.TOGGLE_KEY_NAME, "key.keyboard.j");
		KeyMapping openSettingsKey = bindKey(context, AirPlaceClient.OPEN_SETTINGS_KEY_NAME, "key.keyboard.k");

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			prepareWorld(context, server);

			checkAirPlacement(context, server, modifierKey);
			checkOneBlockPerPress(context, server, modifierKey);
			checkDistanceAdjustment(context, server, modifierKey);
			checkOutOfVanillaRange(context, server, modifierKey);
			checkObstructedRay(context, server, modifierKey);
			checkToggle(context, server, modifierKey, toggleKey);
			checkDisabledMode(context, server, modifierKey, toggleKey);
			checkOneConfigMode(context, server, modifierKey, toggleKey);
			checkOpenSettingsKey(context, openSettingsKey);

			// Leave this world disabled to check the reset on world exit below.
			configure(context, config -> config.setResetOnWorldExit(true));
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(!isEnabled(context), "toggle key should disable air placement before leaving");
		}

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			check(isEnabled(context), "reset on world exit should restore the singleplayer default");

			configure(context, config -> config.setResetOnWorldExit(false));
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(!isEnabled(context), "toggle key should disable air placement before leaving");
		}

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			check(!isEnabled(context), "without reset on world exit the state should carry over");
		}

		configure(context, config -> config.setEnabled(true));
		unbindKey(context, toggleKey);
		unbindKey(context, openSettingsKey);
		screenshotKeyBinds(context);
	}

	/**
	 * Checks that nothing happens in mid-air without the modifier key, and that with it the target is outlined and
	 * the use key places the held block there.
	 */
	private static void checkAirPlacement(final ClientGameTestContext context, final TestServerContext server,
			final KeyMapping modifierKey) {
		BlockPos target = expectedTarget(context, SOUTH);
		check(airTarget(context) == null, "there should be no air target without the modifier key");
		check(outlinePos(context) == null, "no outline should be drawn when looking into the air without the modifier key");
		use(context, null);
		checkPlaced(context, server, target, false, "using a block in mid-air without the modifier key");

		context.getInput().holdKey(modifierKey);
		check(target.equals(airTarget(context)), "the air target should be " + target.toShortString() + ", got " + airTarget(context));
		BlockPos outline = outlinePos(context);
		check(target.equals(outline), "the outline should surround the air target " + target.toShortString() + ", got " + outline);
		context.takeScreenshot("airplace-target-outline");
		context.getInput().releaseKey(modifierKey);

		use(context, modifierKey);
		checkPlaced(context, server, target, true, "using a block in mid-air with the modifier key held");
		BlockState below = context.computeOnClient(client -> client.level.getBlockState(target.below()));
		check(below.isAir(), "the placed block should float in mid-air, but the block below it is " + below);

		context.getInput().holdKey(modifierKey);
		check(airTarget(context) == null, "the ray should hit the placed block, which leaves no air target");
		context.getInput().releaseKey(modifierKey);
	}

	/**
	 * Checks that a press that has placed a block in mid-air does not place a second one against it: not while the use
	 * key is held, not when another mod uses the item again right away, and not when the mouse button bounces. The same
	 * press may still go on in mid-air, and the next press may use the placed block as usual.
	 */
	private static void checkOneBlockPerPress(final ClientGameTestContext context, final TestServerContext server,
			final KeyMapping modifierKey) {
		checkPress(context, server, modifierKey, 1, "holding the use key", () -> {
			context.getInput().holdKey(options -> options.keyUse);
			context.waitTicks(3 * USE_DELAY);
			context.getInput().releaseKey(options -> options.keyUse);
		});
		checkPress(context, server, modifierKey, 1, "another mod using the item again while the use key is held", () -> {
			context.getInput().holdKey(options -> options.keyUse);
			for (int tick = 0; tick < 2 * USE_DELAY; tick++) {
				context.waitTick();
				context.runOnClient(client -> ((MinecraftInvoker) client).airplace$startUseItem());
			}
			context.getInput().releaseKey(options -> options.keyUse);
		});
		for (int gap = 1; gap < USE_DELAY; gap++) {
			int ticks = gap;
			checkPress(context, server, modifierKey, 1, "a second click " + ticks + " ticks later", () -> {
				click(context);
				context.waitTicks(ticks - 1);
				click(context);
			});
		}

		checkPress(context, server, modifierKey, 2, "a second click after vanilla's delay", () -> {
			click(context);
			context.waitTicks(2 * USE_DELAY);
			click(context);
		});
		checkPress(context, server, modifierKey, 2, "turning to another air target with the use key held", () -> {
			context.getInput().holdKey(options -> options.keyUse);
			context.waitTick();
			context.getInput().lookAt(NORTH, 0.0F);
			context.waitTicks(3 * USE_DELAY);
			context.getInput().releaseKey(options -> options.keyUse);
		});
	}

	/**
	 * Runs {@code press} with the modifier key held while looking at an air target, checks how many blocks it placed,
	 * and removes them.
	 */
	private static void checkPress(final ClientGameTestContext context, final TestServerContext server,
			final KeyMapping modifierKey, final int expected, final String situation, final Runnable press) {
		BlockPos target = expectedTarget(context, NORTH_EAST);
		Set<BlockPos> before = placedBlocks(context, server);
		context.getInput().holdKey(modifierKey);
		press.run();
		context.getInput().releaseKey(modifierKey);
		context.waitTicks(SERVER_ANSWER_TICKS);

		checkPlaced(context, server, target, true, situation);
		Set<BlockPos> placed = placedBlocks(context, server);
		placed.removeAll(before);
		GameTestSupport.LOGGER.info("{}: placed {}", situation, placed);
		check(placed.size() == expected, situation + " should place " + expected + " block(s), but it placed " + placed);

		for (BlockPos pos : placed) {
			server.runCommand("setblock %d %d %d minecraft:air".formatted(pos.getX(), pos.getY(), pos.getZ()));
		}
		context.waitFor(client -> placed.stream().allMatch(pos -> client.level.getBlockState(pos).isAir()));
	}

	private static void click(final ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
	}

	/**
	 * Checks that the mouse wheel changes the placement distance instead of the hotbar slot while the modifier key
	 * is held, that the distance stays within its limits and is saved, and that a placement uses it.
	 */
	private static void checkDistanceAdjustment(final ClientGameTestContext context, final TestServerContext server,
			final KeyMapping modifierKey) {
		int slot = selectedSlot(context);
		context.getInput().holdKey(modifierKey);
		context.getInput().scroll(1);
		context.waitTick();
		check(distance(context) == 3.1, "scrolling up with the modifier key should add the 0.10 scroll step, got " + distance(context));
		check(selectedSlot(context) == slot, "scrolling with the modifier key should not change the hotbar slot");
		context.takeScreenshot("airplace-distance-message");

		context.getInput().scroll(-2);
		context.waitTick();
		check(distance(context) == 2.9, "scrolling down two notches should subtract two scroll steps, got " + distance(context));

		context.getInput().scroll(100);
		context.waitTick();
		check(distance(context) == 4.5, "the distance should stop at the 4.50 maximum, got " + distance(context));
		context.getInput().releaseKey(modifierKey);
		check(loadSavedConfig().distances().distance() == 4.5, "the distance should be saved to the config file");

		context.getInput().scroll(1);
		context.waitTick();
		check(selectedSlot(context) != slot, "scrolling without the modifier key should change the hotbar slot");
		check(distance(context) == 4.5, "scrolling without the modifier key should not change the distance");
		context.getInput().scroll(-1);
		context.waitTick();
		check(selectedSlot(context) == slot, "scrolling back should restore the hotbar slot");

		BlockPos target = expectedTarget(context, WEST);
		use(context, modifierKey);
		checkPlaced(context, server, target, true, "placing at the 4.50 maximum distance");

		context.getInput().holdKey(modifierKey);
		context.getInput().scroll(-100);
		context.waitTick();
		check(distance(context) == 0.0, "the distance should stop at the 0.00 minimum, got " + distance(context));
		context.getInput().releaseKey(modifierKey);
		configure(context, config -> config.updateDistances(d -> d.withDistance(3.0)));
	}

	/**
	 * Checks the limit the configuration screen notes: a vanilla server rejects a placement more than about 5 blocks
	 * away, even though the mod sends it.
	 */
	private static void checkOutOfVanillaRange(final ClientGameTestContext context, final TestServerContext server,
			final KeyMapping modifierKey) {
		configure(context, config -> config.updateDistances(
				d -> d.withMaxDistance(OUT_OF_RANGE_DISTANCE).withDistance(OUT_OF_RANGE_DISTANCE)));
		BlockPos target = expectedTarget(context, NORTH);
		context.getInput().holdKey(modifierKey);
		check(target.equals(airTarget(context)), "there should be an air target at the out-of-range distance");
		context.getInput().releaseKey(modifierKey);
		use(context, modifierKey);
		checkPlaced(context, server, target, false, "placing " + OUT_OF_RANGE_DISTANCE + " blocks away");

		configure(context, config -> config.setDistances(Distances.DEFAULTS));
	}

	/**
	 * Checks that a block within the placement distance leaves no air target, so the outline and the use key stay
	 * vanilla: vanilla outlines the block and places against it.
	 */
	private static void checkObstructedRay(final ClientGameTestContext context, final TestServerContext server,
			final KeyMapping modifierKey) {
		configure(context, config -> config.updateDistances(d -> d.withDistance(OBSTRUCTED_DISTANCE)));
		BlockPos behindWall = expectedTarget(context, EAST);
		BlockPos eyes = context.computeOnClient(client -> BlockPos.containing(client.player.getEyePosition()));
		BlockPos wall = eyes.relative(Direction.EAST, WALL_DISTANCE);
		server.runCommand("fill %d %d %d %d %d %d minecraft:stone".formatted(
				wall.getX(), wall.getY() - 2, wall.getZ() - 1, wall.getX(), wall.getY() + 1, wall.getZ() + 1));
		context.waitFor(client -> !client.level.getBlockState(wall).isAir());

		context.getInput().holdKey(modifierKey);
		check(airTarget(context) == null, "a block in front of the target should leave no air target");
		BlockPos outline = outlinePos(context);
		check(wall.equals(outline), "vanilla should outline the wall at " + wall.toShortString() + ", got " + outline);
		context.getInput().releaseKey(modifierKey);

		use(context, modifierKey);
		checkPlaced(context, server, behindWall, false, "using a block at a wall with the modifier key held, behind the wall");
		checkPlaced(context, server, wall.relative(Direction.WEST), true, "using a block at a wall with the modifier key held, in front of the wall");
		configure(context, config -> config.updateDistances(d -> d.withDistance(3.0)));
	}

	/**
	 * Checks that the toggle key turns air placement and the distance adjustment off and on, and saves the state.
	 */
	private static void checkToggle(final ClientGameTestContext context, final TestServerContext server,
			final KeyMapping modifierKey, final KeyMapping toggleKey) {
		check(isEnabled(context), "air placement should be enabled by default");
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(!isEnabled(context), "toggle key should disable air placement");
		check(!loadSavedConfig().isEnabled(), "disabled state should be saved to the config file");
		context.takeScreenshot("airplace-toggled-off");

		BlockPos target = expectedTarget(context, SOUTH_WEST);
		context.getInput().holdKey(modifierKey);
		check(airTarget(context) == null, "there should be no air target while air placement is off");
		int slot = selectedSlot(context);
		context.getInput().scroll(1);
		context.waitTick();
		check(selectedSlot(context) != slot, "scrolling should change the hotbar slot while air placement is off");
		context.getInput().scroll(-1);
		context.waitTick();
		context.getInput().releaseKey(modifierKey);
		use(context, modifierKey);
		checkPlaced(context, server, target, false, "using a block in mid-air while air placement is off");

		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(isEnabled(context), "toggle key should enable air placement again");
		check(loadSavedConfig().isEnabled(), "enabled state should be saved to the config file");
		use(context, modifierKey);
		checkPlaced(context, server, target, true, "using a block in mid-air after enabling air placement again");
	}

	/**
	 * Checks that disabled mode turns air placement and the distance adjustment off, and that the toggle key changes
	 * nothing there.
	 */
	private static void checkDisabledMode(final ClientGameTestContext context, final TestServerContext server,
			final KeyMapping modifierKey, final KeyMapping toggleKey) {
		selectMode(context, ConfigMode.DISABLED);
		BlockPos target = expectedTarget(context, SOUTH_EAST);
		context.getInput().holdKey(modifierKey);
		check(airTarget(context) == null, "there should be no air target in disabled mode");
		int slot = selectedSlot(context);
		context.getInput().scroll(1);
		context.waitTick();
		check(selectedSlot(context) != slot, "scrolling should change the hotbar slot in disabled mode");
		context.getInput().scroll(-1);
		context.waitTick();
		context.getInput().releaseKey(modifierKey);
		check(customDistance(context) == 3.0, "scrolling in disabled mode should not change the distance");

		context.getInput().pressKey(toggleKey);
		context.waitTick();
		context.takeScreenshot("airplace-toggle-in-disabled-mode");
		check(context.computeOnClient(client -> AirPlaceClient.config().isEnabled()),
				"the toggle key should change nothing in disabled mode");
		use(context, modifierKey);
		checkPlaced(context, server, target, false, "using a block in mid-air in disabled mode");
		selectMode(context, ConfigMode.CUSTOM);
	}

	/**
	 * When OneConfig is installed, checks that OneConfig mode uses OneConfig's settings: air placement starts off, the
	 * toggle key turns OneConfig's toggle on and off, and the mouse wheel changes OneConfig's distance, while the mod's
	 * own settings stay as they are. OneConfig's mod card and file must follow every change.
	 */
	private static void checkOneConfigMode(final ClientGameTestContext context, final TestServerContext server,
			final KeyMapping modifierKey, final KeyMapping toggleKey) {
		if (!OneConfigBridge.isAvailable()) {
			GameTestSupport.LOGGER.info("OneConfig is not installed, so OneConfig mode is not checked");
			return;
		}
		selectMode(context, ConfigMode.ONECONFIG);
		check(effective(context).equals(AirPlaceValues.ONECONFIG_DEFAULTS),
				"OneConfig mode should start with OneConfig's defaults, got " + effective(context));
		BlockPos target = expectedTarget(context, NORTH_WEST);
		context.getInput().holdKey(modifierKey);
		check(airTarget(context) == null, "air placement should be off in OneConfig mode until turned on there");
		context.getInput().releaseKey(modifierKey);

		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(oneConfigEnabled(context), "in OneConfig mode the toggle key should turn on OneConfig's toggle");
		check(context.computeOnClient(client -> AirPlaceClient.config().isEnabled()),
				"the toggle key should leave the custom state alone in OneConfig mode");
		use(context, modifierKey);
		checkPlaced(context, server, target, true, "using a block in mid-air in OneConfig mode");
		Path listOn = screenshotOneConfigList(context, "on");
		checkSavedOneConfig(context, "the toggle on", saved -> saved.get(OneConfigBridge.ENABLED_PROPERTY).getAsBoolean());

		context.getInput().holdKey(modifierKey);
		context.getInput().scroll(1);
		context.waitTick();
		context.getInput().releaseKey(modifierKey);
		double oneConfigDistance = context.computeOnClient(
				client -> OneConfigBridge.settings().orElseThrow().distances().distance());
		GameTestSupport.LOGGER.info("In OneConfig mode, scrolling moved OneConfig's distance to {}", oneConfigDistance);
		check(oneConfigDistance == 3.1, "in OneConfig mode the mouse wheel should change OneConfig's distance");
		check(customDistance(context) == 3.0, "the mouse wheel should leave the custom distance alone in OneConfig mode");
		checkSavedOneConfig(context, "the distance 3.10", saved -> Distances.toHundredths(
				saved.get(OneConfigBridge.DISTANCE_PROPERTY).getAsDouble()) == Distances.toHundredths(3.1));

		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(!oneConfigEnabled(context), "in OneConfig mode the toggle key should turn OneConfig's toggle off again");
		Path listOff = screenshotOneConfigList(context, "off");
		checkSavedOneConfig(context, "the toggle off", saved -> !saved.get(OneConfigBridge.ENABLED_PROPERTY).getAsBoolean());
		checkNameBarSwitched(listOn, listOff);

		context.runOnClient(client -> OneConfigBridge.settings().orElseThrow()
				.setDistances(AirPlaceValues.ONECONFIG_DEFAULTS.distances()));
		selectMode(context, ConfigMode.CUSTOM);
	}

	private static boolean oneConfigEnabled(final ClientGameTestContext context) {
		return context.computeOnClient(client -> OneConfigBridge.settings().orElseThrow().isEnabled());
	}

	/** Opens OneConfig's mod list, takes a screenshot of it, and closes it again. */
	private static Path screenshotOneConfigList(final ClientGameTestContext context, final String state) {
		context.runOnClient(client -> OneConfigScreens.openModList());
		context.waitFor(client -> client.gui.screen() != null);
		// Keep the cursor off the card, so that no hover effect changes its colours.
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(ONECONFIG_OPEN_TICKS);
		Path screenshot = context.takeScreenshot("airplace-oneconfig-card-" + state);
		context.setScreen(() -> null);
		return screenshot;
	}

	/**
	 * Waits until OneConfig's file holds what {@code saved} expects, and fails if it does not within
	 * {@link #ONECONFIG_SAVE_TICKS}; OneConfig saves a change on its own, a little later.
	 */
	private static void checkSavedOneConfig(final ClientGameTestContext context, final String what,
			final Predicate<JsonObject> saved) {
		Path file = FabricLoader.getInstance().getConfigDir().resolve(OneConfigBridge.CONFIG_FILE_NAME);
		boolean matches = savedOneConfigMatches(file, saved);
		for (int tick = 0; !matches && tick < ONECONFIG_SAVE_TICKS; tick++) {
			context.waitTick();
			matches = savedOneConfigMatches(file, saved);
		}
		check(matches, "OneConfig should save " + what + " to " + file.getFileName() + ", but it holds "
				+ savedOneConfig(file));
	}

	private static boolean savedOneConfigMatches(final Path file, final Predicate<JsonObject> saved) {
		JsonObject object = savedOneConfig(file);
		try {
			return object != null && saved.test(object);
		} catch (RuntimeException e) {
			return false;
		}
	}

	/** The contents of OneConfig's file, or {@code null} while it cannot be read. */
	private static @Nullable JsonObject savedOneConfig(final Path file) {
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	/**
	 * Checks that the name bar of the mod's card in OneConfig's mod list followed the toggle key: it is the area that
	 * is OneConfig's blue in the screenshot taken with the toggle on and grey in the one taken with the toggle off.
	 * The rest of the list looks the same in both, including the highlighted "Mods" entry and the blue dot on the
	 * card, which stay blue.
	 *
	 * <p>The check depends on how OneConfig draws its mod list, not on the mod icon. If it fails after a OneConfig
	 * update, look at the screenshots to tell a changed look from a card that no longer follows the toggle.
	 */
	private static void checkNameBarSwitched(final Path on, final Path off) {
		BufferedImage onImage = readImage(on);
		BufferedImage offImage = readImage(off);
		int width = onImage.getWidth();
		int height = onImage.getHeight();
		check(offImage.getWidth() == width && offImage.getHeight() == height,
				"the screenshots of OneConfig's mod list should have the same size");

		int switched = 0;
		int minX = width;
		int minY = height;
		int maxX = -1;
		int maxY = -1;
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				if (isOneConfigBlue(onImage.getRGB(x, y)) && isGrey(offImage.getRGB(x, y))) {
					switched++;
					minX = Math.min(minX, x);
					minY = Math.min(minY, y);
					maxX = Math.max(maxX, x);
					maxY = Math.max(maxY, y);
				}
			}
		}

		double share = switched / (double) (width * height);
		String found = switched + " pixels (" + String.format(Locale.ROOT, "%.2f", share * 100) + "% of the screenshot)"
				+ (switched > 0 ? " in (" + minX + ", " + minY + ")-(" + maxX + ", " + maxY + ")" : "");
		GameTestSupport.LOGGER.info("Area of OneConfig's mod list that is blue with the toggle on and grey with it off: {}", found);
		check(share >= NAME_BAR_SHARE_MIN, "the name bar of the mod's card in OneConfig's mod list should be blue with "
				+ "the toggle on and grey with it off, but only " + found + " changed that way; see " + on.getFileName()
				+ " and " + off.getFileName());
	}

	private static BufferedImage readImage(final Path path) {
		try {
			return Objects.requireNonNull(ImageIO.read(path.toFile()), "not an image: " + path);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static boolean isOneConfigBlue(final int rgb) {
		int red = rgb >> 16 & 0xFF;
		int blue = rgb & 0xFF;
		return blue > ONECONFIG_BLUE_MIN && blue - red > ONECONFIG_BLUE_OVER_RED_MIN;
	}

	private static boolean isGrey(final int rgb) {
		int red = rgb >> 16 & 0xFF;
		int blue = rgb & 0xFF;
		return Math.abs(blue - red) < GREY_BLUE_RED_DIFFERENCE_MAX && blue < GREY_BLUE_MAX;
	}

	/** Checks that the "open settings" key binding opens the configuration screen. */
	private static void checkOpenSettingsKey(final ClientGameTestContext context, final KeyMapping openSettingsKey) {
		context.getInput().pressKey(openSettingsKey);
		context.waitForScreen(AirPlaceConfigScreen.class);
		context.setScreen(() -> null);
	}

	private static double customDistance(final ClientGameTestContext context) {
		return context.computeOnClient(client -> AirPlaceClient.config().distances().distance());
	}

	/** Shows the mod's key binding category, which vanilla lists last, so the screenshot shows its translations. */
	private static void screenshotKeyBinds(final ClientGameTestContext context) {
		Options options = context.computeOnClient(client -> client.options);
		context.setScreen(() -> new KeyBindsScreen(null, options));
		int width = context.computeOnClient(client -> client.getWindow().getScreenWidth());
		int height = context.computeOnClient(client -> client.getWindow().getScreenHeight());
		context.getInput().setCursorPos(width / 2.0, height / 2.0);
		context.getInput().scroll(-Integer.MAX_VALUE);
		context.takeScreenshot("airplace-key-binds");
		context.setScreen(() -> null);
	}

	private static int selectedSlot(final ClientGameTestContext context) {
		return context.computeOnClient(client -> Objects.requireNonNull(client.player).getInventory().getSelectedSlot());
	}
}
