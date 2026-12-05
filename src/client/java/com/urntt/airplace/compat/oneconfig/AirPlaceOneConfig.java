package com.urntt.airplace.compat.oneconfig;

import com.urntt.airplace.AirPlaceClient;
import com.urntt.airplace.compat.OneConfigBridge;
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
 * The settings OneConfig manages in OneConfig mode: the toggle, off by default, and the distance settings, with the
 * same defaults and rules as the mod's own. In OneConfig's mod list, the name bar at the bottom of the mod's card
 * switches the toggle and is blue while it is on; the card's right-click menu offers "Enable" and "Disable" too. The
 * mod's own OneConfig page holds the distance sliders. There are no defaults, reset rules, or multiplayer rules;
 * OneConfig's profiles take their place, so once the toggle is on, air placement applies in singleplayer and on every
 * server. Titles, descriptions, and subcategories are the mod's translation keys, which OneConfig translates.
 *
 * <p>Settings are written through their properties in the config tree, never by assigning the fields: OneConfig's
 * card and menus only follow changes made through the properties. A property change is not written to OneConfig's
 * file until OneConfig saves for another reason (for example when its screen closes), so every setter saves right
 * away, like the mod's own configuration. The fields' names are the property ids in {@link OneConfigBridge}.
 */
public final class AirPlaceOneConfig extends Config implements EditableSettings {
	/** The mod icon, as named in {@code fabric.mod.json}, as a resource path for OneConfig's mod card. */
	private static final String ICON_PATH = "/assets/" + AirPlaceClient.MOD_ID + "/icon.png";

	/** The toggle state, shown as the name bar of the mod's card; its property is {@link OneConfigBridge#ENABLED_PROPERTY}. */
	@MasterToggle
	public boolean enabled = AirPlaceValues.ONECONFIG_DEFAULTS.isEnabled();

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
		super(OneConfigBridge.CONFIG_FILE_NAME, ICON_PATH, AirPlaceClient.MOD_ID, Category.UTILITY);
	}

	@Override
	public boolean isEnabled() {
		return this.enabled;
	}

	@Override
	public void setEnabled(final boolean enabled) {
		this.getTree().getProp(OneConfigBridge.ENABLED_PROPERTY).setAs(enabled);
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
		this.setProperty(OneConfigBridge.DISTANCE_PROPERTY, distances.distance());
		this.setProperty(OneConfigBridge.MIN_DISTANCE_PROPERTY, distances.minDistance());
		this.setProperty(OneConfigBridge.MAX_DISTANCE_PROPERTY, distances.maxDistance());
		this.setProperty(OneConfigBridge.SCROLL_STEP_PROPERTY, distances.scrollStep());
		this.save();
	}

	/** Sets a distance setting through its property; the fields are floats. */
	private void setProperty(final String id, final double value) {
		this.getTree().getProp(id).setAs((float) value);
	}

	/** OneConfig has no scene rules; its profiles take their place. */
	@Override
	public @Nullable SceneRules sceneRules() {
		return AirPlaceValues.ONECONFIG_DEFAULTS.sceneRules();
	}
}
