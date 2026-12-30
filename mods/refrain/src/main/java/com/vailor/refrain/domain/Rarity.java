package com.vailor.refrain.domain;

/** Every number that says how often allays come, how many and for how long. Distances are in blocks, times in ticks. */
public final class Rarity {
	public static final int A_DAY = 24_000;

	// How often one comes near a player who spends a whole day where they live. Not every one is met, and in wide open lands far fewer are,
	// which is why yellow has more than pink. RatesTest measures it, and must be asked again whenever a distance or time below changes.
	public static final double GREEN_A_DAY = 1.6;
	public static final double RED_A_DAY = .21;
	public static final double ORANGE_A_DAY = .21;
	public static final double PINK_A_DAY = .084;
	public static final double YELLOW_A_DAY = .18;
	/** Caves are everywhere, and whoever mines spends days in them. Fewer than half are met. */
	public static final double GRAY_A_DAY = 1;

	/** The dice are thrown this often for each player, or once for all who are together. */
	public static final int THROWN_EVERY = 200;
	/** One in so many brings a second of its color. */
	public static final int COMPANY = 8;

	/** So many wild ones at most within so far of a player. Players as close as that to each other count as one. Who comes back to where others wait finds no more either. */
	public static final int MOST = 2;
	public static final int CROWD = 96;

	/** How far from the player they appear, and up to where they do so only out of sight. The game does not draw one farther off than 28. */
	public static final int NEAREST = 24;
	public static final int FARTHEST = 40;
	public static final int UNSEEN = 32;
	/** The same in caves, where a wall is never far and a longer way would lead elsewhere. */
	public static final int NEAREST_IN_CAVES = 12;
	public static final int FARTHEST_IN_CAVES = 28;
	/** In caves, how many places the way from the player is followed through. */
	public static final int CAVES = 12_000;
	/** Under the open sky, how far below the ground a player still counts as being there. */
	public static final int IN_A_HOLE = 6;
	/** So far below the open land a cave begins. Nearer to it are cellars. */
	public static final int UNDER_THE_LAND = 8;
	/** How many places are tried. */
	public static final int TRIES = 40;
	/** Blocks of air that a wild one can fly about in. What has less room than that is somebody's cage. */
	public static final int ROOM = 4000;

	/** How far one strays from where it appeared. */
	public static final int ROAMS = 16;
	/** Farther than that somebody has taken it. */
	public static final int TAKEN = 64;
	/** It stays while a player is as near as this, and for so long after. */
	public static final int COMPANY_NEAR = 64;
	public static final int WAITS = 6000;

	/** As near as this one has met it, if one can see it. */
	public static final int MEETS = 16;

	private Rarity() {
	}

	/** How often one of a color comes in a day. */
	public static double aDay(Color color) {
		return switch (color) {
			case GREEN -> GREEN_A_DAY;
			case RED -> RED_A_DAY;
			case ORANGE -> ORANGE_A_DAY;
			case PINK -> PINK_A_DAY;
			case YELLOW -> YELLOW_A_DAY;
			case GRAY -> GRAY_A_DAY;
		};
	}
}
