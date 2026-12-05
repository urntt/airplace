package com.urntt.airplace.gametest;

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
import static com.urntt.airplace.gametest.GameTestSupport.prepareWorld;
import static com.urntt.airplace.gametest.GameTestSupport.selectMode;
import static com.urntt.airplace.gametest.GameTestSupport.unbindKey;
import static com.urntt.airplace.gametest.GameTestSupport.use;

import com.mojang.blaze3d.platform.InputConstants;
import com.urntt.airplace.AirPlaceClient;
import com.urntt.airplace.compat.OneConfigBridge;
import com.urntt.airplace.config.AirPlaceConfigScreen;
import com.urntt.airplace.config.AirPlaceValues;
import com.urntt.airplace.config.ConfigMode;
import com.urntt.airplace.config.Distances;
import com.urntt.airplace.config.EditableSettings;
import java.util.Objects;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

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
	/** A placement distance vanilla servers reject: the target block is more than 5.5 blocks from the eyes. */
	private static final double OUT_OF_RANGE_DISTANCE = 7.0;
	/** Placement distance in the obstruction check, and the distance from the eyes' block to the wall in front of it. */
	private static final double OBSTRUCTED_DISTANCE = 4.0;
	private static final int WALL_DISTANCE = 3;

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
		check(!loadSavedConfig().enabled(), "disabled state should be saved to the config file");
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
		check(loadSavedConfig().enabled(), "enabled state should be saved to the config file");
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
		check(context.computeOnClient(client -> AirPlaceClient.config().enabled()),
				"the toggle key should change nothing in disabled mode");
		use(context, modifierKey);
		checkPlaced(context, server, target, false, "using a block in mid-air in disabled mode");
		selectMode(context, ConfigMode.CUSTOM);
	}

	/**
	 * When OneConfig is installed, checks that OneConfig mode uses OneConfig's settings: air placement starts off, the
	 * toggle key turns OneConfig's toggle on, and the mouse wheel changes OneConfig's distance, while the mod's own
	 * settings stay as they are.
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
		check(context.computeOnClient(client -> OneConfigBridge.settings().orElseThrow().enabled()),
				"in OneConfig mode the toggle key should turn on OneConfig's toggle");
		check(context.computeOnClient(client -> AirPlaceClient.config().enabled()),
				"the toggle key should leave the custom state alone in OneConfig mode");
		use(context, modifierKey);
		checkPlaced(context, server, target, true, "using a block in mid-air in OneConfig mode");

		context.getInput().holdKey(modifierKey);
		context.getInput().scroll(1);
		context.waitTick();
		context.getInput().releaseKey(modifierKey);
		double oneConfigDistance = context.computeOnClient(
				client -> OneConfigBridge.settings().orElseThrow().distances().distance());
		GameTestSupport.LOGGER.info("In OneConfig mode, scrolling moved OneConfig's distance to {}", oneConfigDistance);
		check(oneConfigDistance == 3.1, "in OneConfig mode the mouse wheel should change OneConfig's distance");
		check(customDistance(context) == 3.0, "the mouse wheel should leave the custom distance alone in OneConfig mode");

		context.runOnClient(client -> {
			EditableSettings oneConfig = OneConfigBridge.settings().orElseThrow();
			oneConfig.setEnabled(AirPlaceValues.ONECONFIG_DEFAULTS.enabled());
			oneConfig.setDistances(AirPlaceValues.ONECONFIG_DEFAULTS.distances());
		});
		selectMode(context, ConfigMode.CUSTOM);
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
