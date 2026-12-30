package com.vailor.stonewake.domain;

/** Repairing a golem with a piece of what it is made of. */
public final class Mending {
	private Mending() {
	}

	/**
	 * Its health after one more piece, or what it was if nothing is missing.
	 *
	 * @param pieces how many make a golem whole that was all but gone
	 */
	public static float after(float health, float full, int pieces) {
		return health >= full ? health : Math.min(full, health + full / pieces);
	}
}
