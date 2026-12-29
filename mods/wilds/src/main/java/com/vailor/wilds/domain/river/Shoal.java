package com.vailor.wilds.domain.river;

/** How fast piranhas eat. Many small mouths, but never so fast that a healthy swimmer cannot get out. */
public final class Shoal {
	/** Ticks between two bites of one fish. */
	public static final int BITES_EVERY = 25;
	/** Ticks a fish darts away after a bite, to make room for the next. */
	public static final int DARTS_FOR = 12;
	/** Bites from the whole shoal that strip one piece of meat. */
	static final int BITES_A_PIECE = 12;

	private Shoal() {
	}

	/** Whether a bite, the {@code n}th at this lump of meat, finishes a piece of it. */
	public static boolean finishesPiece(int n) {
		return n > 0 && n % BITES_A_PIECE == 0;
	}

	/** Every other piece had a bone in it. */
	public static boolean leavesBone(int n) {
		return finishesPiece(n) && n / BITES_A_PIECE % 2 == 1;
	}
}
