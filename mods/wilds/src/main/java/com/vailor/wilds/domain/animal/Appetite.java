package com.vailor.wilds.domain.animal;

/** Remembers when an animal is next hungry, in game time, so it needs no counting and survives saving. */
public record Appetite(long hungryAt) {
	public boolean isHungry(long now) {
		return now >= hungryAt;
	}

	public Appetite fed(long now, Diet diet) {
		return new Appetite(now + diet.mealLasts());
	}

	/** A hunter that failed rests, but never forgets a meal it already had. */
	public Appetite gaveUp(long now, Diet diet) {
		return new Appetite(Math.max(hungryAt, now + diet.restAfterFailure()));
	}
}
