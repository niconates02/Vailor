package com.vailor.household.domain.elf;

/** Elves work at night, as they always have, and nap while the sun is high. Not all at once, so that the house never stands still. */
public final class Day {
	public static final int LENGTH = 24_000;
	private static final int NAPS_FROM = 5_000;
	private static final int SHIFTS = 3;

	private Day() {
	}

	/** @param shift any number that is always the same for one elf */
	public static boolean isNapTime(long clock, int shift) {
		long from = NAPS_FROM + (long) Math.floorMod(shift, SHIFTS) * Spirits.A_NAP;
		long time = Math.floorMod(clock, (long) LENGTH);
		return time >= from && time < from + Spirits.A_NAP;
	}

	public static long number(long clock) {
		return Math.floorDiv(clock, (long) LENGTH);
	}
}
