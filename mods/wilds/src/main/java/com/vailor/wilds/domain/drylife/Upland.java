package com.vailor.wilds.domain.drylife;

/** The sense a mountain animal has for ground. */
public final class Upland {
	/** Blocks of distance that one block of height is worth. */
	private static final double HEIGHT_COUNTS = 2.5;

	private Upland() {
	}

	/** What a place is worth to one that flees; the most is best. Never a step closer to what it flees from. */
	public static double worth(double climb, double dangerNow, double dangerThere) {
		return dangerThere <= dangerNow ? Double.NEGATIVE_INFINITY : HEIGHT_COUNTS * climb + dangerThere - dangerNow;
	}

	/** Which of those that arrive together are rams: one in a small herd, two from the fourth animal on. */
	public static boolean isRam(int place) {
		return place == 0 || place == 3;
	}
}
