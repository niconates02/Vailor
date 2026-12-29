package com.vailor.encore.domain.animal;

/** The hours an animal of the day is up and about, from a little before sunrise until dusk. */
public final class Daytime {
	private static final int DAY = 24000;
	private static final int UP = 23000;
	private static final int DOWN = 12500;

	private Daytime() {
	}

	public static boolean isAwake(long clock) {
		long time = Math.floorMod(clock, DAY);
		return time >= UP || time < DOWN;
	}
}
