package com.vailor.wilds.domain.desert;

/** A lizard lets go of its tail once, and has to grow it back before it can do so again. */
public final class LostTail {
	/** Half a day until it is whole. */
	static final int GROWS_FOR = 12000;
	/** Lengths it shows on the way, from none to all. */
	public static final int WHOLE = 4;

	private LostTail() {
	}

	/** @param since ticks since it was lost, negative if it never was */
	public static int length(long since) {
		return since < 0 || since >= GROWS_FOR ? WHOLE : (int) (since * WHOLE / GROWS_FOR);
	}

	public static boolean canBeShed(long since) {
		return length(since) == WHOLE;
	}
}
