package com.vailor.harvest.domain.cooking;

/** Why someone would choose this dish over another. */
public enum Purpose {
	/** Just food. */
	NONE(0),
	/** Quicker feet. */
	TRAVEL(90),
	/** Quicker hands. */
	WORK(90),
	/** Heals a little. */
	WARMTH(8),
	/** Steadies the nerves, and takes the edge off a blow. */
	COMFORT(60);

	private final int seconds;

	Purpose(int seconds) {
		this.seconds = seconds;
	}

	public int seconds() {
		return seconds;
	}
}
