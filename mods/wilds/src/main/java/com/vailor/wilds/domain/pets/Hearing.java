package com.vailor.wilds.domain.pets;

import com.vailor.wilds.domain.Spot;

/** What a fennec makes of a noise: only things that move, only below it, and only so far. */
public final class Hearing {
	public static final double ASIDE = 12;
	public static final double DOWN = 16;
	/** Anything higher is not under the ground it stands on. */
	static final double AT_LEAST_BELOW = 2;
	/** Blocks per tick. Slower than this is silent. */
	static final double SILENT = 0.02;

	private Hearing() {
	}

	/** @param covered whether solid ground lies over the creature */
	public static boolean hears(Spot ears, Spot creature, double speed, boolean covered) {
		double below = ears.y() - creature.y();
		return covered && speed > SILENT && below >= AT_LEAST_BELOW && below <= DOWN
				&& Math.hypot(ears.x() - creature.x(), ears.z() - creature.z()) <= ASIDE;
	}
}
