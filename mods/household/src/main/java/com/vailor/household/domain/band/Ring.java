package com.vailor.household.domain.band;

/** Who sits where round a fire. Up to four in one circle, more in two. */
public record Ring(double way, double far) {
	private static final int ONE_CIRCLE = 4;
	private static final double INNER = 1.5;
	private static final double OUTER = 2.9;

	/** @param way an angle in radians, @param far from the middle of the fire */
	public static Ring seat(int which, int many) {
		int inner = many <= ONE_CIRCLE ? many : many / 2;
		return which < inner ? new Ring(2 * Math.PI * which / inner, INNER)
				: new Ring(2 * Math.PI * (which - inner + 0.5) / (many - inner), OUTER);
	}
}
