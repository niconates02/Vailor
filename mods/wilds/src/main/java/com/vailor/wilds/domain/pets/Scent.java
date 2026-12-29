package com.vailor.wilds.domain.pets;

/** How a hound leads someone along a trail: ahead of them, but never out of their sight. */
public final class Scent {
	/** Animals nearer than this can be seen without a hound. */
	static final double IN_PLAIN_SIGHT = 8;
	static final double SMELLS = 48;
	/** It waits when its owner falls this far behind, and goes on once they are within the second number. */
	static final double WAITS_AT = 10;
	static final double GOES_ON_AT = 6;
	static final double FOUND = 5;

	private Scent() {
	}

	public static double range() {
		return SMELLS;
	}

	public static boolean isWorthFollowing(double toOwner) {
		return toOwner > IN_PLAIN_SIGHT && toOwner <= SMELLS;
	}

	public static boolean waits(boolean waiting, double toOwner) {
		return toOwner > (waiting ? GOES_ON_AT : WAITS_AT);
	}

	public static boolean isFound(double toAnimal) {
		return toAnimal <= FOUND;
	}
}
