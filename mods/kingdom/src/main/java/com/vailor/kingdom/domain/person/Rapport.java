package com.vailor.kingdom.domain.person;

/** How two characters suit each other. Always the same for the same two, whichever of them asks. */
public final class Rapport {
	private Rapport() {
	}

	/** What a talk between them does to their liking. Below nothing for a few unlucky pairs. */
	public static double talk(Personality one, Personality two) {
		return -0.03 + 0.09 * chemistry(one, two) + 0.03 * shared(one, two) + (sameTaste(one, two) ? 0.02 : 0);
	}

	/** How quickly they grow fond of each other by what they go through together, about 1. */
	public static double pace(Personality one, Personality two) {
		return 0.65 + 0.5 * chemistry(one, two) + 0.15 * shared(one, two) + (sameTaste(one, two) ? 0.15 : 0);
	}

	private static double chemistry(Personality one, Personality two) {
		long mixed = (one.seed() ^ two.seed()) * 0x9E3779B97F4A7C15L;
		return (mixed >>> 48) / 65535.0;
	}

	private static long shared(Personality one, Personality two) {
		return one.traits().stream().filter(two::has).count();
	}

	private static boolean sameTaste(Personality one, Personality two) {
		return one.likes().equals(two.likes());
	}
}
