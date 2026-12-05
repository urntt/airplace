package com.urntt.airplace.config;

import org.jspecify.annotations.Nullable;

/**
 * An immutable set of settings.
 *
 * @param enabled    the current state
 * @param distances  the placement distance and its limits
 * @param sceneRules where air placement may be active and what a reset restores, or {@code null} for everywhere and
 *                   nothing
 */
public record AirPlaceValues(boolean enabled, Distances distances, @Nullable SceneRules sceneRules)
		implements AirPlaceSettings {
	/** The defaults of the mod's own settings: air placement is on, and every server is ruled out. */
	public static final AirPlaceValues DEFAULTS = new AirPlaceValues(true, Distances.DEFAULTS, SceneRules.DEFAULTS);

	/**
	 * The defaults of the OneConfig settings: air placement is off until the player turns it on with the toggle on the
	 * mod's OneConfig card, and then applies in singleplayer and on every server.
	 */
	public static final AirPlaceValues ONECONFIG_DEFAULTS = new AirPlaceValues(false, Distances.DEFAULTS, null);

	/** Applied in disabled mode: air placement is off, and nothing would turn it on. */
	public static final AirPlaceValues DISABLED = new AirPlaceValues(false, Distances.DEFAULTS, SceneRules.DEFAULTS);

	@Override
	public boolean isEnabled() {
		return this.enabled;
	}

	/** Copies the current values of {@code settings}. */
	public static AirPlaceValues copyOf(final AirPlaceSettings settings) {
		return new AirPlaceValues(settings.isEnabled(), settings.distances(), settings.sceneRules());
	}
}
