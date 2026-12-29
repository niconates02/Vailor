package com.vailor.dread.domain;

public enum StalkPhase {
	/** Out of the way: not yet arrived, or backing off. */
	DISTANT,
	/** Standing where it can see the player. */
	WATCHING,
	/** Creeping nearer whenever the player looks elsewhere. */
	CLOSING,
	/** Coming for the player. */
	HUNTING;

	/** Reads a saved name; anything unknown starts over at a distance. */
	public static StalkPhase byName(String name) {
		for (StalkPhase phase : values()) {
			if (phase.name().equals(name)) {
				return phase;
			}
		}
		return DISTANT;
	}
}
