package com.vailor.wilds.domain.animal;

/**
 * How often an animal hunts and how much it leaves behind. Times are in game ticks.
 *
 * @param mealLasts   from a kill until the next hunt
 * @param restAfterFailure from a failed hunt until the next one
 * @param leaves      how many of the prey's own kind must remain nearby after the kill
 */
public record Diet(int mealLasts, int restAfterFailure, int leaves) {
	/** Eats nothing that runs away. */
	public static final Diet GRAZER = new Diet(0, 0, 0);

	public Diet {
		if (mealLasts < 0 || restAfterFailure < 0 || leaves < 0) {
			throw new IllegalArgumentException("a diet cannot be negative");
		}
	}

	public static Diet hunter(int mealLasts, int restAfterFailure, int leaves) {
		return new Diet(mealLasts, restAfterFailure, leaves);
	}

	public boolean hunts() {
		return mealLasts > 0;
	}

	/** Whether this animal may be killed for food without wronging a player or emptying the area. */
	public boolean mayTake(Quarry quarry) {
		return hunts() && !quarry.keptByPlayer() && !quarry.young() && quarry.othersNearby() >= leaves;
	}
}
