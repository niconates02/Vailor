package com.vailor.dread.domain;

/** On which nights the dead are carried. */
public final class Omens {
	private static final double IN_RAIN = 2;
	private static final double WITHOUT_MOON = 2;

	private Omens() {
	}

	/** How many times likelier than on a dry night with a full moon. @param moonlight from 0 at new moon to 1 at full */
	public static double weight(boolean rain, double moonlight) {
		double dark = 1 - Math.clamp(moonlight, 0, 1);
		return (rain ? IN_RAIN : 1) * (1 + dark * (WITHOUT_MOON - 1));
	}
}
