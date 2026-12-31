package com.vailor.wilds.domain.dappled;

/** The shape geese fly in: one ahead, the others behind it on two arms, each a little to the side of the last. */
public final class Wedge {
	private static final double BACK = 2.2;
	private static final double ASIDE = 1.9;

	/** Blocks behind the leader and to its left; a negative number is to its right. */
	public record Place(double back, double left) {
	}

	private Wedge() {
	}

	/** @param number 0 for the leader, 1 and 2 for the first on each arm, and so on */
	public static Place of(int number) {
		if (number < 0) {
			throw new IllegalArgumentException("nobody flies ahead of the leader");
		}
		int row = (number + 1) / 2;
		return new Place(row * BACK, row * ASIDE * (number % 2 == 1 ? 1 : -1));
	}
}
