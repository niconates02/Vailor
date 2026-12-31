package com.vailor.wilds.domain.opensea;

/** A slow full loop in the water, always at the same pace. */
public final class Somersault {
	/** Ticks for the whole loop. */
	public static final int LASTS = 44;
	/** Half as high as the loop. */
	public static final double RADIUS = 1.5;
	private static final double CIRCLE = 2 * Math.PI;

	private Somersault() {
	}

	/** Blocks for each tick along the loop. */
	public static double speed() {
		return CIRCLE * RADIUS / LASTS;
	}

	/** Radians turned so far. */
	public static double turned(double ticks) {
		return Math.clamp(ticks / LASTS, 0, 1) * CIRCLE;
	}
}
