package com.vailor.kingdom.domain.person;

/**
 * Someone lying hurt on the ground.
 *
 * @param ticksLeft until it is too late
 * @param tended how much help they have had, in ticks of someone tending them
 */
public record Injury(int ticksLeft, int tended) {
	/** Long enough to run across a town. */
	public static final int TIME_TO_LIVE = 90 * 20;
	public static final int CARE_NEEDED = 60;

	public static Injury fresh() {
		return new Injury(TIME_TO_LIVE, 0);
	}

	/** @param held when true time stands still for them, as it does while help is being given or the ruler is away */
	public Injury after(int ticks, boolean held) {
		return held ? this : new Injury(Math.max(0, ticksLeft - ticks), tended);
	}

	public Injury tend(int ticks) {
		return new Injury(ticksLeft, tended + ticks);
	}

	public boolean isFatal() {
		return ticksLeft <= 0;
	}

	public boolean isRescued() {
		return tended >= CARE_NEEDED;
	}
}
