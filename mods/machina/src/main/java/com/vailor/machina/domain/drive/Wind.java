package com.vailor.machina.domain.drive;

/** How fast the wind turns a mill, in turns a minute. */
public final class Wind {
	public static final int CALMEST = 8;
	public static final int BLOCKS_PER_STEP = 16;
	public static final int MOST_FROM_HEIGHT = 8;
	public static final int RAIN = 4;
	public static final int THUNDER = 8;

	private Wind() {
	}

	/** What a high place adds to the calmest wind. */
	public static int fromHeight(int blocksAboveSea) {
		return Math.clamp(Math.floorDiv(blocksAboveSea, BLOCKS_PER_STEP), 0, MOST_FROM_HEIGHT);
	}

	/** What bad weather adds. */
	public static int fromWeather(boolean raining, boolean thundering) {
		return thundering ? THUNDER : raining ? RAIN : 0;
	}

	public static int speed(int blocksAboveSea, boolean raining, boolean thundering) {
		return CALMEST + fromHeight(blocksAboveSea) + fromWeather(raining, thundering);
	}
}
