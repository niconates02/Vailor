package com.vailor.stonewake.domain.swamp;

/** A long arm coming down in front of it. Where it comes down is settled as it goes up, so there is time to step aside. */
public final class Blow {
	/** From the middle of the heap to the end of its hand. */
	public static final double REACH = 3.2;
	/** Begun no farther off than this, it lands on whoever stays where they are. */
	public static final double BEGINS_WITHIN = 2.7;
	private static final double HALF_AS_WIDE = 1.1;

	private Blow() {
	}

	/**
	 * Whether it hits somebody.
	 *
	 * @param x    how far east of the heap they stand, {@code z} how far south
	 * @param yaw  where the blow goes, in the game's degrees
	 * @param half half the width of whoever stands there
	 */
	public static boolean hits(double x, double z, double yaw, double half) {
		double way = Math.toRadians(yaw), ahead = -x * Math.sin(way) + z * Math.cos(way), aside = x * Math.cos(way) + z * Math.sin(way);
		return ahead > -half && ahead <= REACH + half && Math.abs(aside) <= HALF_AS_WIDE + half;
	}
}
