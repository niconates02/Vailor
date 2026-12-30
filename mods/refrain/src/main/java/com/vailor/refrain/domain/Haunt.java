package com.vailor.refrain.domain;

import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/** A kind of land and the colors that live there. */
public enum Haunt {
	LUSH_CAVES(true, Color.GREEN),
	DAPPLED_FOREST(false, Color.RED, Color.ORANGE, Color.PINK),
	FLOWERS(false, Color.YELLOW),
	/** Every dark cave but the lush ones and the deep dark. Comes last: under a forest one is here. */
	CAVES(true, Color.GRAY);

	private final boolean underground;
	private final List<Color> colors;

	Haunt(boolean underground, Color... colors) {
		this.underground = underground;
		this.colors = List.of(colors);
	}

	public boolean underground() {
		return underground;
	}

	public int nearest() {
		return underground ? Rarity.NEAREST_IN_CAVES : Rarity.NEAREST;
	}

	public int farthest() {
		return underground ? Rarity.FARTHEST_IN_CAVES : Rarity.FARTHEST;
	}

	public List<Color> colors() {
		return colors;
	}

	/** One throw for somebody who is there. @return which color comes, if any */
	public Optional<Color> thrown(RandomGenerator dice) {
		double left = dice.nextDouble() * Rarity.A_DAY / Rarity.THROWN_EVERY;
		for (Color color : colors) {
			left -= Rarity.aDay(color);
			if (left < 0) {
				return Optional.of(color);
			}
		}
		return Optional.empty();
	}

	/** How many come together. Never more than there is still room for. */
	public static int party(int wildOnesNear, RandomGenerator dice) {
		return Math.min(dice.nextInt(Rarity.COMPANY) == 0 ? 2 : 1, Math.max(0, Rarity.MOST - wildOnesNear));
	}
}
