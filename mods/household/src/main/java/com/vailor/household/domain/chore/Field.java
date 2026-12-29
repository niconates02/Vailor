package com.vailor.household.domain.chore;

import com.vailor.household.domain.Spot;

/** Ground marked out by two corners. */
public record Field(Spot first, Spot second) {
	public static final int LONGEST = 32;
	public static final int HIGHEST = 8;

	public Spot min() {
		return new Spot(Math.min(first.x(), second.x()), Math.min(first.y(), second.y()), Math.min(first.z(), second.z()));
	}

	public Spot max() {
		return new Spot(Math.max(first.x(), second.x()), Math.max(first.y(), second.y()), Math.max(first.z(), second.z()));
	}

	public boolean isTooBig() {
		Spot min = min(), max = max();
		return max.x() - min.x() >= LONGEST || max.z() - min.z() >= LONGEST || max.y() - min.y() >= HIGHEST;
	}
}
