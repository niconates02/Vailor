package com.vailor.household.domain.chore;

/** How much of one thing may be taken or put down. */
public final class Portion {
	private Portion() {
	}

	/** @param leave how many have to stay */
	public static int toTake(int there, int leave, int wanted) {
		return Math.max(0, Math.min(there - leave, wanted));
	}

	/** @param most how many there may be, or 0 for no end */
	public static int toBring(int there, int most, int held) {
		return most == 0 ? held : Math.clamp(most - (long) there, 0, held);
	}
}
