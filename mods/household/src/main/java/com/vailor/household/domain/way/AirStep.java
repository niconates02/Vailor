package com.vailor.household.domain.way;

/** The small magic of elves: a step through the air, for when feet will not do. It takes time, so short ways are still worth having. */
public final class AirStep {
	/** A way longer than this is not walked. */
	public static final int LONG_WALK = 24;
	private static final int GATHERING = 30;
	private static final double PER_BLOCK = 2.5;

	private AirStep() {
	}

	/** @param steps how long the way on foot is */
	public static boolean isBetter(boolean leadsThere, int steps) {
		return !leadsThere || steps > LONG_WALK;
	}

	public static int ticks(double distance) {
		return GATHERING + (int) Math.round(PER_BLOCK * distance);
	}
}
