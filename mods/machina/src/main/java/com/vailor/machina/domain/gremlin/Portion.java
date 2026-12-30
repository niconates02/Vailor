package com.vailor.machina.domain.gremlin;

/** How much a gremlin carries at a time, and when a walk is worth it. */
public final class Portion {
	public static final int MOST = 16;
	private static final int WORTH_A_WALK = 8;

	private Portion() {
	}

	/**
	 * How many to bring to a slot, or 0 if it has enough. A slot is filled up as soon as a whole portion fits, so also a
	 * machine that takes many at once gets them.
	 *
	 * @param holds how many are in the slot
	 * @param limit how many fit in at most
	 */
	public static int toBring(int holds, int limit) {
		return holds == 0 || holds + MOST <= limit ? Math.min(MOST, limit - holds) : 0;
	}

	/** Whether finished goods should be fetched: when there are enough, or when no more are coming. */
	public static boolean isDue(int finished, boolean running) {
		return finished >= (running ? WORTH_A_WALK : 1);
	}
}
