package com.vailor.wilds.domain.coast;

/**
 * Where families of sea otters may settle. The sea is divided into squares, and only the middle of each will do, so that
 * two families are never neighbours, not even when one of them is out of sight, in land that is not loaded.
 */
public final class HomeWater {
	/** Blocks along the side of a square. */
	private static final int SQUARE = 192;
	private static final int MIDDLE_FROM = 56;
	/** Up to here, so that at least {@link #APART} blocks remain to the middle of the next square. */
	private static final int MIDDLE_TO = 136;
	/** Blocks between two families in different squares. */
	public static final int APART = SQUARE - (MIDDLE_TO - MIDDLE_FROM);

	private HomeWater() {
	}

	public static boolean isMiddle(int x, int z) {
		return isBetween(x, MIDDLE_FROM, MIDDLE_TO) && isBetween(z, MIDDLE_FROM, MIDDLE_TO);
	}

	private static boolean isBetween(int at, int from, int to) {
		int within = Math.floorMod(at, SQUARE);
		return within >= from && within < to;
	}
}
