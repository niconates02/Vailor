package com.vailor.household.domain.band;

import com.vailor.household.domain.Spot;
import com.vailor.household.domain.elf.Day;

/** How many wild elves there are, where, and for how long. All the numbers are here. */
public final class Rarity {
	public static final int GROUP_LEAST = 3;
	public static final int GROUP_MOST = 9;
	/** Of four bands, so many are groups and so many pairs. The rest are single elves. */
	public static final int GROUPS_IN_FOUR = 2;
	public static final int PAIRS_IN_FOUR = 1;
	/** One in so many chunks brings a band, each of these thrown by itself. */
	public static final int ON_THE_SURFACE = 2000;
	public static final int IN_A_PALE_GARDEN = 10;
	public static final int IN_A_DAPPLED_FOREST = 100;
	public static final int IN_CAVES = 1200;
	public static final int IN_THE_NETHER = 1000;
	public static final int IN_A_GEODE = 600;
	public static final int IN_THE_END = 100;
	/** A chunk is not thrown again before so much time has been played, however often somebody comes by. */
	public static final int LAND_RESTS = 60 * Day.LENGTH;
	/** They stay for so many days, counted from when a player first comes as near as {@link #MET}. */
	public static final int SHORTEST_STAY = 3 * Day.LENGTH;
	public static final int LONGEST_STAY = 5 * Day.LENGTH;
	public static final int MET = 64;
	/** They go no farther than this from where they came. */
	public static final int ROAMS = 160;
	public static final int ROAMS_IN_A_GEODE = 5;
	/** No player is nearer than this when they come. */
	public static final int UNSEEN = 48;
	/** One band's camp from another's. */
	public static final int CLEAR_OF_CAMPS = 24;
	/** From nooks, beds and villages. */
	public static final int CLEAR_OF_HOMES = 64;
	/** From the middle of the End, where the dragon lives. */
	public static final int CLEAR_OF_THE_DRAGON = 700;
	/** One in so many fires is still to be seen by day, cold. */
	public static final int COLD_FIRES = 3;

	private Rarity() {
	}

	public static boolean isTheDragons(Spot spot) {
		return Math.hypot(spot.x(), spot.z()) < CLEAR_OF_THE_DRAGON;
	}
}
