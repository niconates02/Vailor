package com.vailor.harvest.domain.cooking;

import com.vailor.harvest.domain.Nourishment;

/**
 * One thing a cook can make.
 *
 * @param id         its name in the game's registry, so part of players' saves
 * @param richness   how much saturation comes with each point of hunger, as vanilla counts it
 */
public record Dish(String id, Family family, int hunger, float richness, Purpose purpose, Serving serving) {
	/** Between one drink and the next, of whatever kind. Hunger limits how often one eats, but nothing else would limit this. */
	public static final int SECONDS_BETWEEN_DRINKS = 60;
	/** A drink helps no longer than this, so that nobody is under its effect all the time. */
	private static final int LONGEST_HELP_OF_A_DRINK = 45;

	public Nourishment nourishment() {
		return new Nourishment(hunger, hunger * richness * 2);
	}

	public boolean growsDull() {
		return family.growsDull();
	}

	/** Goes down even on a full stomach. */
	public boolean isDrink() {
		return family == Family.DRINKS && serving == Serving.BOTTLE;
	}

	/** For how long it helps in the way of its purpose. */
	public int helpsForSeconds() {
		return isDrink() ? Math.min(purpose.seconds(), LONGEST_HELP_OF_A_DRINK) : purpose.seconds();
	}

	public boolean isFeast() {
		return serving == Serving.TABLE;
	}
}
