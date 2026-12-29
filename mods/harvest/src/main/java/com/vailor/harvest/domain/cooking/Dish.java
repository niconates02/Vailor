package com.vailor.harvest.domain.cooking;

import com.vailor.harvest.domain.Nourishment;

/**
 * One thing a cook can make.
 *
 * @param id         its name in the game's registry, so part of players' saves
 * @param richness   how much saturation comes with each point of hunger, as vanilla counts it
 */
public record Dish(String id, Family family, int hunger, float richness, Purpose purpose, Serving serving) {
	public Nourishment nourishment() {
		return new Nourishment(hunger, hunger * richness * 2);
	}

	public boolean growsDull() {
		return family.growsDull();
	}

	public boolean isFeast() {
		return serving == Serving.TABLE;
	}
}
