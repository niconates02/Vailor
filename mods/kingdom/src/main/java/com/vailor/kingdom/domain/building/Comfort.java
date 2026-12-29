package com.vailor.kingdom.domain.building;

/** How pleasant a building is. Each part counts up to a limit, so piling up one thing does not help. */
final class Comfort {
	private static final double SPACE_PER_BED_WANTED = 12;
	private static final double HEADROOM_WANTED = 3;
	private static final double LIGHT_WANTED = 10;
	private static final double SORTS_WANTED = 6;

	private Comfort() {
	}

	static double of(int floor, int space, int beds, double light, int sorts) {
		if (floor == 0) {
			return 0;
		}
		double room = upTo(1, floor / (SPACE_PER_BED_WANTED * Math.max(1, beds)));
		double height = upTo(1, space / (HEADROOM_WANTED * floor));
		return 0.35 * room + 0.1 * height + 0.2 * upTo(1, light / LIGHT_WANTED) + 0.35 * upTo(1, sorts / SORTS_WANTED);
	}

	private static double upTo(double limit, double value) {
		return Math.min(limit, value);
	}
}
