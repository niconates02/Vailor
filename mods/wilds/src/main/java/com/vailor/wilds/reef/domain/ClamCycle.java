package com.vailor.wilds.reef.domain;

import java.util.function.IntUnaryOperator;

/** When a giant clam opens, when it shuts, and how slowly a pearl grows in it. Times are in ticks. */
public final class ClamCycle {
	public static final int SHORTEST_SHUT = 200;
	public static final int LONGEST_SHUT = 500;
	public static final int SHORTEST_OPEN = 160;
	public static final int LONGEST_OPEN = 320;
	/** Growth chances come about once every 68 seconds, so a pearl takes about four days of the game. */
	public static final int CHANCES_PER_PEARL = 70;

	private ClamCycle() {
	}

	/**
	 * How long the clam stays as it is.
	 *
	 * @param below gives a random number from zero up to, but not including, its argument
	 */
	public static int timeUntilItMoves(boolean open, IntUnaryOperator below) {
		int shortest = open ? SHORTEST_OPEN : SHORTEST_SHUT;
		int longest = open ? LONGEST_OPEN : LONGEST_SHUT;
		return shortest + below.applyAsInt(longest - shortest + 1);
	}

	/** Whether this chance to grow makes a pearl. A clam holds one at a time, and grows none on dry land. */
	public static boolean growsPearl(boolean holdsPearl, boolean underWater, IntUnaryOperator below) {
		return underWater && !holdsPearl && below.applyAsInt(CHANCES_PER_PEARL) == 0;
	}

	/** Only an open clam gives its pearl away. */
	public static boolean givesPearl(boolean holdsPearl, boolean open) {
		return holdsPearl && open;
	}
}
