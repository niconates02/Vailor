package com.vailor.stonewake.domain.hay;

/** The bundle a hay golem carries its harvest in. */
public final class Bundle {
	/** So many different things fit in, each as high as a stack. */
	public static final int PLACES = 9;
	/** With so many places taken it goes to a chest, though more is ripe. */
	private static final int HEAVY = 6;
	private static final int SIZES = 3;

	private Bundle() {
	}

	/** How big it looks: 0 for nothing, 3 for as much as it can carry. */
	public static int size(int taken) {
		return Math.min(SIZES, (taken * SIZES + PLACES - 1) / PLACES);
	}

	/** Whether it is time to put it away. */
	public static boolean isDue(int taken, boolean moreToCut) {
		return taken >= HEAVY || taken > 0 && !moreToCut;
	}
}
