package com.urntt.airplace.config;

import java.util.function.UnaryOperator;

/**
 * Settings that the toggle key, the mouse wheel, and the reset rules can change: the mod's own settings and the ones
 * registered with OneConfig. Every change is saved.
 */
public interface EditableSettings extends AirPlaceSettings {
	void setEnabled(boolean enabled);

	void setDistances(Distances distances);

	/** Replaces the distances with {@code change} applied to them and returns the result. */
	default Distances updateDistances(final UnaryOperator<Distances> change) {
		Distances distances = change.apply(this.distances());
		this.setDistances(distances);
		return distances;
	}
}
