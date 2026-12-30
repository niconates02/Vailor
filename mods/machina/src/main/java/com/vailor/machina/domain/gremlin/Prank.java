package com.vailor.machina.domain.gremlin;

/** What a wild gremlin does to a running machine. */
public enum Prank {
	/** The machine stands still for a while. */
	JAM,
	/** One thing out of it goes into the gremlin's pocket. */
	SNATCH;

	public static final int JAMS_FOR = 300;
	private static final double SNATCHES = 0.4;

	/**
	 * @param pocketFree whether it carries nothing yet
	 * @param goods whether there is something to take
	 * @param dice from 0 to 1
	 */
	public static Prank choose(boolean pocketFree, boolean goods, double dice) {
		return pocketFree && goods && dice < SNATCHES ? SNATCH : JAM;
	}
}
