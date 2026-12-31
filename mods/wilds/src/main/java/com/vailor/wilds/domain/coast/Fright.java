package com.vailor.wilds.domain.coast;

/** What sends a gull up: not that somebody is near, but how fast they move. */
public final class Fright {
	/** Blocks of distance for each block a tick. Runners scare it from about 8 blocks, walkers from 6, and who creeps gets within 2. */
	private static final double BLOCKS_PER_SPEED = 28;
	public static final double FARTHEST = 10;

	private Fright() {
	}

	/** @param speed in blocks a tick */
	public static boolean takes(double distance, double speed) {
		return distance < Math.min(FARTHEST, speed * BLOCKS_PER_SPEED);
	}
}
