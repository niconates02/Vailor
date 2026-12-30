package com.vailor.stonewake.domain.clay;

/** How many leads a clay golem handles, and which animals it goes for. */
public final class Leads {
	/** Coiled on its shoulder and at animals together. */
	public static final int MOST = 4;
	private static final double STRAYS_FROM = 8;
	private static final double STRAYS_TO = 32;

	private Leads() {
	}

	/** Near its home an animal is where it belongs, and far off it is somebody else's. */
	public static boolean isStray(double fromHome) {
		return fromHome > STRAYS_FROM && fromHome <= STRAYS_TO;
	}

	public static boolean isAtHome(double fromHome) {
		return fromHome <= STRAYS_FROM;
	}

	/** How many more it takes from a chest for so many animals. */
	public static int missing(int coiled, int atAnimals, int animals) {
		return Math.max(0, Math.min(animals, MOST - atAnimals) - coiled);
	}
}
