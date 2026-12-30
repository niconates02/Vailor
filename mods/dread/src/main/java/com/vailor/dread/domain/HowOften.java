package com.vailor.dread.domain;

/**
 * How often the horrors that seek somebody out do so: all of it in this one place, to be changed after play.
 * Each figure is for somebody who is in the right place all the time. What else must be true, such as not
 * two nights running or not two at once, makes it a little less.
 */
public final class HowOften {
	/** A chance comes up this often for each player. */
	public static final int TICKS_BETWEEN_CHANCES = 400;

	/** Awake under a roof: one night in so many. */
	private static final double LATCHWIGHT_NIGHTS = 4;
	/** Out of doors: one night in so many, if it is dry and the moon is full. {@link Omens} makes it more. */
	private static final double CORTEGE_NIGHTS = 12;
	/** In a forest at night, or by day where its roof is dark: one night in so many. Measured in {@code WightNightTest}. */
	private static final double WIGHT_NIGHTS = 4;
	/** In a cave below y 40: once in so many hours of play. */
	private static final double SNUFFWICK_HOURS = 1;

	/**
	 * The game brings Snuffwicks to dark caves by itself too, few of them near anybody. Its weight among the other
	 * monsters there, which have some 515 between them, and of the chances that gives it, it takes one in so many.
	 */
	public static final int SNUFFWICK_WEIGHT = 5;
	public static final int SNUFFWICK_RARITY = 5;

	/** It is dark enough for monsters for about this long. */
	private static final int TICKS_IN_A_NIGHT = 10_000;
	private static final int TICKS_IN_AN_HOUR = 72_000;

	/** What one chance is worth, from 0 to 1. */
	public static final double LATCHWIGHT = perChance(1 / LATCHWIGHT_NIGHTS, TICKS_IN_A_NIGHT);
	public static final double CORTEGE = perChance(1 / CORTEGE_NIGHTS, TICKS_IN_A_NIGHT);
	public static final double WIGHT = perChance(1 / WIGHT_NIGHTS, TICKS_IN_A_NIGHT);
	public static final double SNUFFWICK = TICKS_BETWEEN_CHANCES / (SNUFFWICK_HOURS * TICKS_IN_AN_HOUR);

	private HowOften() {
	}

	/** What each of many chances must be worth for it to happen at all, in so long a time, this likely. */
	static double perChance(double inAll, int ticks) {
		return 1 - Math.pow(1 - inAll, (double) TICKS_BETWEEN_CHANCES / ticks);
	}
}
