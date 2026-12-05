package com.urntt.airplace.compat.oneconfig;

import com.urntt.airplace.AirPlaceClient;
import com.urntt.airplace.config.AirPlaceValues;
import com.urntt.airplace.config.Distances;
import com.urntt.airplace.config.EditableSettings;
import com.urntt.airplace.config.SceneRules;
import com.urntt.airplace.config.SettingKeys;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle;
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider;

/**
 * The settings OneConfig manages in OneConfig mode: the toggle on the mod's card, off by default, and the distance
 * settings, with the same defaults and rules as the mod's own. There are no defaults, reset rules, or multiplayer
 * rules; OneConfig's profiles take their place, so once the toggle is on, air placement applies in singleplayer and on
 * every server. Titles, descriptions, and subcategories are the mod's translation keys, which OneConfig translates.
 */
public final class AirPlaceOneConfig extends Config implements EditableSettings {
	/**
	 * OneConfig keeps its files in the same config directory as the mod's own {@code airplace.json} and watches them
	 * for changes, so its file needs a name of its own.
	 */
	private static final String FILE_NAME = AirPlaceClient.MOD_ID + "-oneconfig.json";

	/** The mod icon, as named in {@code fabric.mod.json}, as a resource path for OneConfig's mod card. */
	private static final String ICON_PATH = "/assets/" + AirPlaceClient.MOD_ID + "/icon.png";

	/** The toggle on the mod's OneConfig card, which is the toggle state. */
	@MasterToggle
	public boolean enabled = AirPlaceValues.ONECONFIG_DEFAULTS.enabled();

	@Slider(
			title = SettingKeys.DISTANCE,
			description = SettingKeys.DISTANCE + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_DISTANCE,
			min = 0.0F,
			max = (float) Distances.DISTANCE_LIMIT,
			step = (float) Distances.MIN_SCROLL_STEP)
	public float distance = (float) AirPlaceValues.ONECONFIG_DEFAULTS.distances().distance();

	@Slider(
			title = SettingKeys.SCROLL_STEP,
			description = SettingKeys.SCROLL_STEP + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_DISTANCE,
			min = (float) Distances.MIN_SCROLL_STEP,
			max = (float) Distances.MAX_SCROLL_STEP,
			step = (float) Distances.MIN_SCROLL_STEP)
	public float scrollStep = (float) AirPlaceValues.ONECONFIG_DEFAULTS.distances().scrollStep();

	@Slider(
			title = SettingKeys.MIN_DISTANCE,
			description = SettingKeys.MIN_DISTANCE + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_DISTANCE,
			min = 0.0F,
			max = (float) Distances.DISTANCE_LIMIT,
			step = (float) Distances.MIN_SCROLL_STEP)
	public float minDistance = (float) AirPlaceValues.ONECONFIG_DEFAULTS.distances().minDistance();

	@Slider(
			title = SettingKeys.MAX_DISTANCE,
			description = SettingKeys.MAX_DISTANCE + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_DISTANCE,
			min = 0.0F,
			max = (float) Distances.DISTANCE_LIMIT,
			step = (float) Distances.MIN_SCROLL_STEP)
	public float maxDistance = (float) AirPlaceValues.ONECONFIG_DEFAULTS.distances().maxDistance();

	public AirPlaceOneConfig() {
		super(FILE_NAME, ICON_PATH, AirPlaceClient.MOD_ID, Category.UTILITY);
	}

	@Override
	public boolean enabled() {
		return this.enabled;
	}

	@Override
	public void setEnabled(final boolean enabled) {
		this.enabled = enabled;
		this.save();
	}

	/**
	 * The distances OneConfig holds, normalized like the mod's own: OneConfig's sliders are independent, so the
	 * minimum may exceed the maximum there, and its values are floats.
	 */
	@Override
	public Distances distances() {
		return new Distances(this.distance, this.minDistance, this.maxDistance, this.scrollStep);
	}

	@Override
	public void setDistances(final Distances distances) {
		this.distance = (float) distances.distance();
		this.minDistance = (float) distances.minDistance();
		this.maxDistance = (float) distances.maxDistance();
		this.scrollStep = (float) distances.scrollStep();
		this.save();
	}

	/** OneConfig has no scene rules; its profiles take their place. */
	@Override
	public @Nullable SceneRules sceneRules() {
		return AirPlaceValues.ONECONFIG_DEFAULTS.sceneRules();
	}
}
