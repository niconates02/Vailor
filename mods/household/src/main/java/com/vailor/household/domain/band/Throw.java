package com.vailor.household.domain.band;

import java.util.random.RandomGenerator;

/** Whether elves are about is thrown once for each chunk, when somebody first comes near it, and not again for a long time. */
public final class Throw {
	private Throw() {
	}

	/** @param last when it was thrown before, or null */
	public static boolean isDue(Long last, long now) {
		return last == null || now - last >= Rarity.LAND_RESTS;
	}

	public static boolean bringsABand(Haunt haunt, RandomGenerator dice) {
		return dice.nextInt(haunt.oneIn()) == 0;
	}
}
