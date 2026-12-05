package com.urntt.airplace.config;

import org.jspecify.annotations.Nullable;

/**
 * The values air placement reads. Implemented by the mod's own configuration, by the OneConfig integration, and by
 * the constant {@link AirPlaceValues} sets.
 */
public interface AirPlaceSettings {
	/** The current state, as switched by the toggle key. */
	boolean isEnabled();

	Distances distances();

	/**
	 * Where air placement may be active and what a reset restores, or {@code null} if it may be active everywhere and
	 * nothing is reset: OneConfig has no such rules, because its profiles take their place.
	 */
	@Nullable SceneRules sceneRules();
}
