package com.vailor.stonewake.domain.hay;

/** From sunrise until the sun is down. */
public final class WorkingHours {
	private static final int DAY = 24000;
	private static final int BEGINS = 23500;
	private static final int ENDS = 12500;

	private WorkingHours() {
	}

	/** @param clock the time of the world, which counts on from day to day */
	public static boolean isWorkTime(long clock) {
		long time = Math.floorMod(clock, (long) DAY);
		return time >= BEGINS || time < ENDS;
	}
}
