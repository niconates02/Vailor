package com.vailor.encore.domain.animal;

/** Remembers when an animal is next hungry, in game time, so it needs no counting and survives saving. */
public record Appetite(long hungryAt) {
	public boolean isHungry(long now) {
		return now >= hungryAt;
	}

	/** It ate, and is full for so many ticks. */
	public Appetite fed(long now, int lasts) {
		return new Appetite(now + lasts);
	}

	/** It failed and rests, but never forgets a meal it already had. */
	public Appetite gaveUp(long now, int rests) {
		return new Appetite(Math.max(hungryAt, now + rests));
	}
}
