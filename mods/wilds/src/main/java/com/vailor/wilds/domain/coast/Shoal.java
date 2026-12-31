package com.vailor.wilds.domain.coast;

/** Where each tuna swims in its shoal: a loose diamond behind the one in front, some a little higher, some lower. */
public final class Shoal {
	private static final double BACK = 1.5;
	private static final double ASIDE = 1.2;
	private static final double HIGH = 0.7;

	/** Blocks behind the leader, to its left and above it. */
	public record Place(double back, double left, double up) {
	}

	private Shoal() {
	}

	/** @param number 1 for the first behind the leader */
	public static Place of(int number) {
		if (number < 1) {
			throw new IllegalArgumentException("the leader has no place to keep");
		}
		int row = (number + 1) / 2;
		return new Place(row * BACK, (number % 2 == 1 ? 1 : -1) * ASIDE * (row % 2 == 1 ? 1 : 0.6),
				number % 3 == 0 ? HIGH : number % 3 == 1 ? 0 : -HIGH);
	}

	/** How hard a follower swims: as fast as the leader at its place, harder the further it has fallen behind. */
	public static double haste(double behind) {
		return Math.min(1.7, 1 + Math.max(0, behind - 0.5) * 0.14);
	}
}
