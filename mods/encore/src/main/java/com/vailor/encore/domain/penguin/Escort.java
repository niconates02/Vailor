package com.vailor.encore.domain.penguin;

/** What penguins alongside do for a boat. */
public final class Escort {
	/** More than this many are company, not help. */
	public static final int MOST = 3;
	private static final double FIRST = 0.25;
	private static final double EACH_FURTHER = 0.07;

	private Escort() {
	}

	/** How many times faster a boat goes with so many penguins beside it: 1, 1.25, 1.32, 1.39 and no more. */
	public static double boost(int penguins) {
		int counted = Math.clamp(penguins, 0, MOST);
		return counted == 0 ? 1 : 1 + FIRST + EACH_FURTHER * (counted - 1);
	}
}
