package com.vailor.encore.domain.termite;

/**
 * Whether a termite may gnaw at a block.
 *
 * @param dead whether it is dead wood at all: living trees, planks and anything carpentered are not
 * @param wild whether it grew there, rather than having been put there by someone
 * @param mayChangeTheWorld whether creatures are allowed to
 */
public record Deadwood(boolean dead, boolean wild, boolean mayChangeTheWorld) {
	/** Mouthfuls until nothing is left of a log. */
	public static final int BITES = 3;

	public boolean isFood() {
		return dead && wild && mayChangeTheWorld;
	}
}
