package com.urntt.airplace.config;

/**
 * The placement distance and the settings that limit and step it, in blocks. Every instance is normalized: the
 * values have two decimals, the maximum distance is at most {@link #DISTANCE_LIMIT}, the minimum distance is at most
 * the maximum, the distance lies between them, and the scroll step lies between {@link #MIN_SCROLL_STEP} and
 * {@link #MAX_SCROLL_STEP}. Values that are not finite fall back to the defaults.
 *
 * @param distance    the placement distance, from the player's eyes along the view direction
 * @param minDistance the shortest placement distance the mouse wheel can select
 * @param maxDistance the longest placement distance the mouse wheel can select
 * @param scrollStep  how much one mouse wheel notch changes the placement distance
 */
public record Distances(double distance, double minDistance, double maxDistance, double scrollStep) {
	/** Largest value the minimum and maximum distance accept. */
	public static final double DISTANCE_LIMIT = 10.0;
	/**
	 * Smallest scroll step: one hundredth of a block, the precision of every distance setting. A literal, so that
	 * OneConfig's option annotations can use it.
	 */
	public static final double MIN_SCROLL_STEP = 0.01;
	/** Largest scroll step. */
	public static final double MAX_SCROLL_STEP = 1.0;

	private static final double DEFAULT_DISTANCE = 3.0;
	private static final double DEFAULT_MIN_DISTANCE = 0.0;
	private static final double DEFAULT_MAX_DISTANCE = 4.5;
	private static final double DEFAULT_SCROLL_STEP = 0.1;

	public static final Distances DEFAULTS =
			new Distances(DEFAULT_DISTANCE, DEFAULT_MIN_DISTANCE, DEFAULT_MAX_DISTANCE, DEFAULT_SCROLL_STEP);

	public Distances {
		maxDistance = normalize(maxDistance, DEFAULT_MAX_DISTANCE, 0.0, DISTANCE_LIMIT);
		minDistance = normalize(minDistance, DEFAULT_MIN_DISTANCE, 0.0, maxDistance);
		distance = normalize(distance, DEFAULT_DISTANCE, minDistance, maxDistance);
		scrollStep = normalize(scrollStep, DEFAULT_SCROLL_STEP, MIN_SCROLL_STEP, MAX_SCROLL_STEP);
	}

	public Distances withDistance(final double distance) {
		return new Distances(distance, this.minDistance, this.maxDistance, this.scrollStep);
	}

	/** Returns these distances moved by {@code notches} mouse wheel notches of the scroll step. */
	public Distances scrolled(final int notches) {
		return this.withDistance(this.distance + notches * this.scrollStep);
	}

	/** Sets the minimum distance, raising the maximum distance if it would be smaller. */
	public Distances withMinDistance(final double minDistance) {
		return new Distances(this.distance, minDistance, Math.max(this.maxDistance, minDistance), this.scrollStep);
	}

	/** Sets the maximum distance, lowering the minimum distance if it would be larger. */
	public Distances withMaxDistance(final double maxDistance) {
		return new Distances(this.distance, Math.min(this.minDistance, maxDistance), maxDistance, this.scrollStep);
	}

	public Distances withScrollStep(final double scrollStep) {
		return new Distances(this.distance, this.minDistance, this.maxDistance, scrollStep);
	}

	/**
	 * Converts a distance in blocks to the nearest whole number of hundredths, the precision of every distance
	 * setting.
	 */
	public static int toHundredths(final double blocks) {
		return (int) Math.round(blocks * 100.0);
	}

	public static double fromHundredths(final int hundredths) {
		return hundredths / 100.0;
	}

	private static double normalize(final double value, final double fallback, final double min, final double max) {
		double finite = Double.isFinite(value) ? value : fallback;
		return fromHundredths(toHundredths(Math.clamp(finite, min, max)));
	}
}
