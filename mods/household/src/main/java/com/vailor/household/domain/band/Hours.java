package com.vailor.household.domain.band;

import com.vailor.household.domain.elf.Day;

/** The day of those who live outdoors. It is the other way round from that of a house elf. */
public final class Hours {
	public enum Doing { TRAVEL, SIT, SLEEP }

	private static final int CAMPS_AT = 11_800;
	private static final int LIES_DOWN_AT = 15_000;
	/** One stays up longer and plays. */
	private static final int PLAYS_UNTIL = 18_500;
	private static final int GETS_UP_AT = 23_700;

	private Hours() {
	}

	/** Ticks until the end of this night, or of the next one if it is day. */
	public static long untilMorning(long clock) {
		return Math.floorMod(GETS_UP_AT - clock, (long) Day.LENGTH);
	}

	public static Doing at(long clock, boolean piper) {
		long time = Math.floorMod(clock, (long) Day.LENGTH);
		if (time < CAMPS_AT || time >= GETS_UP_AT) {
			return Doing.TRAVEL;
		}
		return time < (piper ? PLAYS_UNTIL : LIES_DOWN_AT) ? Doing.SIT : Doing.SLEEP;
	}
}
