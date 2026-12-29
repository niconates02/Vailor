package com.vailor.encore.domain.barnacle;

/** How a barnacle stalks someone between two lashes. */
public final class Prowl {
	/** Of water above it: nobody who paddles at the top, or sits in a boat, has to fear it. */
	public static final int DEEP = 18;
	/** Near enough for its tongue, with some water left to swim away through. */
	public static final double CLOSE_ENOUGH = 8;

	private Prowl() {
	}

	/** How high it may go: never above the deep, unless it is there already. */
	public static double ceiling(double own, int seaLevel) {
		return Math.max(own, seaLevel - DEEP);
	}

	/** @return how high it swims after someone */
	public static double height(double own, double prey, int seaLevel) {
		return Math.min(prey, ceiling(own, seaLevel));
	}

	public static boolean follows(double distance) {
		return distance > CLOSE_ENOUGH;
	}
}
