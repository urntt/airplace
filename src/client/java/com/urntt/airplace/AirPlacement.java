package com.urntt.airplace;

import com.urntt.airplace.config.Distances;
import com.urntt.airplace.config.EditableSettings;
import com.urntt.airplace.config.SettingKeys;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

/**
 * Air placement, built on vanilla's own interaction code.
 *
 * <p>While the Air Place mode is on, the mod casts the same ray vanilla uses for the crosshair, with the placement
 * distance as its length. When the ray hits nothing, vanilla still returns a {@link BlockHitResult} miss that carries
 * the end point in the air, the face pointing back toward the player, and the block containing the end point. That
 * block is the air target: it is outlined like a block under the crosshair, and a regular (non-miss) copy of the
 * result is handed to vanilla's item use, which then places the block as if the player had clicked that face.
 *
 * <p>From then on, the placed block is under the crosshair, so using the item again would place a second block against
 * it. Vanilla does that a few ticks later while the use key is still held, and a mod that repeats uses faster, such as
 * Accurate Block Placement, in the very next frame. {@link #allowsUse} keeps one press from placing that second block.
 */
public final class AirPlacement {
	/** Name of the placement distance in the action bar message, shared with the settings. */
	public static final Component DISTANCE_NAME = Component.translatable(SettingKeys.DISTANCE);

	/**
	 * The block the current press of the use key last placed in mid-air, or {@code null} if it placed none there.
	 */
	private static @Nullable BlockPos placedInMidAir;
	/** Whether the use key has been pressed since the last item use. */
	private static boolean usePressed;

	private AirPlacement() {
	}

	/**
	 * Returns whether the Air Place mode is on: the modifier key is held, the feature is active in the current
	 * scene, and the player may build (not in spectator or adventure mode).
	 */
	public static boolean isModeOn(final Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		return player != null && player.mayBuild() && AirPlaceClient.modifierKey().isDown()
				&& AirPlaceClient.controller().isActive();
	}

	/**
	 * Returns the air target as a regular block hit, or {@code null} if the Air Place mode is off, the ray hits a
	 * block within the placement distance, or the block at its end is not empty space that a placement would
	 * replace (air, a fluid, or a plant such as short grass).
	 *
	 * @param partialTicks the same partial tick vanilla uses for its crosshair target at this point
	 */
	public static @Nullable BlockHitResult findTarget(final Minecraft minecraft, final float partialTicks) {
		Entity cameraEntity = minecraft.getCameraEntity();
		if (cameraEntity == null || minecraft.level == null || !isModeOn(minecraft)) {
			return null;
		}

		double distance = AirPlaceClient.config().effective().distances().distance();
		HitResult hitResult = cameraEntity.pick(distance, partialTicks, false);
		if (!(hitResult instanceof BlockHitResult miss) || miss.getType() != HitResult.Type.MISS) {
			return null;
		}
		BlockPos pos = miss.getBlockPos();
		if (!minecraft.level.getBlockState(pos).canBeReplaced() || !minecraft.level.getWorldBorder().isWithinBounds(pos)) {
			return null;
		}
		return new BlockHitResult(miss.getLocation(), miss.getDirection(), pos, false);
	}

	/**
	 * Notes that the game has taken a press of the use key, which may start another item use.
	 */
	public static void onUsePressed() {
		usePressed = true;
	}

	/**
	 * Returns whether an item use may go on, whoever started it: vanilla for a press of the use key, vanilla repeating
	 * it while the key is held, or another mod. Only the rest of a press that has placed a block in mid-air is
	 * restricted: until the key is released, it goes on only in mid-air and at vanilla's pace, never against a block. A
	 * new press is always allowed, except on the block just placed while vanilla's delay between two uses still runs,
	 * because a mouse button that bounces sends such a press.
	 *
	 * @param airTarget the air target of this use, or {@code null} if it has none
	 * @param useDelay the ticks left before vanilla repeats a held use key
	 */
	public static boolean allowsUse(final Minecraft minecraft, final @Nullable BlockHitResult airTarget, final int useDelay) {
		boolean newPress = usePressed;
		usePressed = false;
		if (placedInMidAir == null) {
			return true;
		}

		boolean samePress = newPress
				? airTarget == null && useDelay > 0 && placedInMidAir.equals(blockInReach(minecraft))
				: minecraft.options.keyUse.isDown();
		if (!samePress) {
			placedInMidAir = null;
			return true;
		}
		return airTarget != null && useDelay == 0;
	}

	/**
	 * Remembers the block if an item use has placed one at its air target.
	 */
	public static void afterUse(final Minecraft minecraft, final BlockHitResult airTarget) {
		BlockPos pos = airTarget.getBlockPos();
		if (minecraft.level != null && !minecraft.level.getBlockState(pos).canBeReplaced()) {
			placedInMidAir = pos;
		}
	}

	/**
	 * Returns the block under the crosshair within the player's reach. Unlike {@link Minecraft#hitResult}, it already
	 * sees a block placed since vanilla last updated the crosshair target.
	 */
	private static @Nullable BlockPos blockInReach(final Minecraft minecraft) {
		Entity cameraEntity = minecraft.getCameraEntity();
		if (cameraEntity == null || minecraft.player == null) {
			return null;
		}
		HitResult hitResult = cameraEntity.pick(minecraft.player.blockInteractionRange(), 1.0F, false);
		return hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
	}

	/**
	 * Replaces the block outline vanilla has just extracted with a full block outline around the air target, so
	 * vanilla draws it in its own style. Vanilla's rules for showing the outline, such as a hidden HUD, still apply.
	 */
	public static void extractOutline(final LevelExtractionContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		BlockHitResult target = findTarget(minecraft, context.deltaTracker().getGameTimeDeltaPartialTick(false));
		if (target != null) {
			boolean highContrast = minecraft.options.highContrastBlockOutline().get();
			context.levelState().blockOutlineRenderState =
					new BlockOutlineRenderState(target.getBlockPos(), false, highContrast, Shapes.block());
		}
	}

	/**
	 * Handles mouse wheel notches that vanilla would use to switch hotbar slots. While the Air Place mode is on, they
	 * change the placement distance in the settings of the configuration mode by the scroll step each, and the action
	 * bar shows the new distance.
	 *
	 * @return whether the notches were used, so the hotbar selection must stay unchanged
	 */
	public static boolean scroll(final Minecraft minecraft, final int wheel) {
		LocalPlayer player = minecraft.player;
		EditableSettings settings = AirPlaceClient.config().editable().orElse(null);
		if (player == null || settings == null || !isModeOn(minecraft)) {
			return false;
		}

		Distances distances = settings.updateDistances(current -> current.scrolled(wheel));
		player.sendOverlayMessage(Options.genericValueLabel(DISTANCE_NAME,
				Component.literal(format(distances.distance()))));
		return true;
	}

	/**
	 * Formats a distance in blocks with two decimals, the precision of every distance setting.
	 */
	public static String format(final double blocks) {
		return String.format(Locale.ROOT, "%.2f", blocks);
	}
}
