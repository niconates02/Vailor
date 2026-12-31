package com.vailor.wilds.domain.coast;

/**
 * Whether a group turns up at all. The game asks for each animal by itself, so a chance taken there would tear every
 * group apart. This one gives the same answer to all who ask at the same moment in the same place.
 */
public final class Arrival {
	private Arrival() {
	}

	/** @param oneIn how many groups are turned away for each that comes, plus one */
	public static boolean comes(long seed, long moment, int x, int z, int oneIn) {
		long mixed = seed ^ moment * 0x9E3779B97F4A7C15L ^ x * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
		mixed = (mixed ^ mixed >>> 30) * 0xBF58476D1CE4E5B9L;
		mixed = (mixed ^ mixed >>> 27) * 0x94D049BB133111EBL;
		return Math.floorMod(mixed ^ mixed >>> 31, oneIn) == 0;
	}
}
