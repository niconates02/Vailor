package com.vailor.household.domain.band;

import java.util.random.RandomGenerator;

/** How many are on their way together. How often each comes stands in {@link Rarity}. */
public enum Party {
	GROUP, PAIR, SINGLE;

	/** How many come. Small groups are more frequent than large ones. */
	public static int size(RandomGenerator dice) {
		int four = dice.nextInt(4);
		if (four < Rarity.GROUPS_IN_FOUR) {
			int sizes = Rarity.GROUP_MOST - Rarity.GROUP_LEAST + 1;
			return Rarity.GROUP_LEAST + Math.min(dice.nextInt(sizes), dice.nextInt(sizes));
		}
		return four < Rarity.GROUPS_IN_FOUR + Rarity.PAIRS_IN_FOUR ? 2 : 1;
	}

	public static Party of(int many) {
		return many == 1 ? SINGLE : many == 2 ? PAIR : GROUP;
	}
}
