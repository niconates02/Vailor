package com.vailor.wilds.domain.animal;

import java.util.List;

/** The hours an animal is up and about. The rest of the day it rests: basks, sleeps or hangs in the water. */
public record DailyRhythm(List<Hours> active) {
	public static final int DAY = 24000;

	/** From one time of day up to another, in ticks after sunrise. May run past midnight. */
	public record Hours(int from, int to) {
		boolean contain(int time) {
			return from <= to ? time >= from && time < to : time >= from || time < to;
		}
	}

	public static final DailyRhythm ALWAYS = new DailyRhythm(List.of(new Hours(0, DAY)));
	public static final DailyRhythm BY_DAY = new DailyRhythm(List.of(new Hours(23000, 12500)));
	public static final DailyRhythm BY_NIGHT = new DailyRhythm(List.of(new Hours(12000, 23500)));
	public static final DailyRhythm DAWN_AND_DUSK = new DailyRhythm(List.of(new Hours(22000, 3000), new Hours(10500, 15000)));

	public DailyRhythm {
		active = List.copyOf(active);
	}

	public boolean isActiveAt(long clock) {
		int time = Math.floorMod(clock, DAY);
		return active.stream().anyMatch(hours -> hours.contain(time));
	}
}
