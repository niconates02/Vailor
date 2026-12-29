package com.vailor.wilds.domain.river;

/**
 * How many animals one stretch of river feeds. Every kind shares the same total, so no matter how many
 * kinds there are, a river is alive but never crowded.
 */
public final class RiverLife {
	/** Blocks around a new animal in which the others are counted. */
	public static final int STRETCH = 48;
	/** Animals of all kinds together, fish included, vanilla fish not. */
	static final int MOST = 12;

	private RiverLife() {
	}

	/**
	 * @param all      animals of every kind already on this stretch
	 * @param ofKind   how many of those are of the new one's kind
	 * @param mostOfKind what its own kind puts up with
	 */
	public static boolean hasRoomFor(int all, int ofKind, int mostOfKind) {
		return all < MOST && ofKind < mostOfKind;
	}
}
