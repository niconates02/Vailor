package com.vailor.machina.domain.metal;

/** How red copper warms to its work: ever faster while it digs, and slow again after a pause. */
public final class Momentum {
	/** Digging this long makes it as fast as it gets. */
	public static final int TICKS_TO_MOST = 200;
	/** Going from one block to the next is no pause. */
	public static final int PAUSE = 40;
	/**
	 * Added to the speed as Efficiency is, so 5 becomes 8.5. It must not multiply: with Efficiency V that would dig
	 * stone at a touch, for which the game asks a beacon.
	 */
	public static final double MOST = 3.5;
	private static final int STEP = 10;

	private int dug;
	private int rested;

	public void tick(boolean digging) {
		if (digging) {
			dug = Math.min(TICKS_TO_MOST, dug + 1);
			rested = 0;
		} else if (++rested > PAUSE) {
			dug = 0;
		}
	}

	/** Grows in steps of half a second. */
	public double bonus() {
		return MOST * (dug / STEP * STEP) / TICKS_TO_MOST;
	}

	public boolean atRest() {
		return dug == 0;
	}
}
