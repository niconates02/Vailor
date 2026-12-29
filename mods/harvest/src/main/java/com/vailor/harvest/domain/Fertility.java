package com.vailor.harvest.domain;

/** How much a patch of soil has to give, from 0 (spent) to 100 (as rich as it gets). */
public record Fertility(int points) {
	public static final int MAX = 100;
	/** Untouched soil, and the level that rest alone can bring soil back to. */
	public static final Fertility NATURAL = new Fertility(60);

	public Fertility {
		if (points < 0 || points > MAX) {
			throw new IllegalArgumentException("fertility out of range: " + points);
		}
	}

	public Fertility plus(int amount) {
		return new Fertility(Math.clamp((long) points + amount, 0, MAX));
	}

	public boolean isFull() {
		return points == MAX;
	}

	public SoilQuality quality() {
		return SoilQuality.of(this);
	}
}
