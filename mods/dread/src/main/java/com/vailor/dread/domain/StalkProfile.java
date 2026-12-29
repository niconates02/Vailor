package com.vailor.dread.domain;

/**
 * The temperament of one kind of stalker. A new creature that stalks is a new profile, not new
 * rules. Distances are in blocks, times in seconds.
 *
 * @param watchRange close enough to stop and watch
 * @param keepAway   while only watching, it backs off from a player nearer than this
 * @param closeRange how near it creeps before it dares to hunt
 * @param huntRange  how near it must be to start a hunt
 * @param closeAt    dread that lets it close in; below this it never hunts
 * @param huntAt     dread that starts a hunt
 * @param nerve      how long it bears being looked at
 * @param rest       how long it stays away after withdrawing
 */
public record StalkProfile(double watchRange, double keepAway, double closeRange, double huntRange,
		double closeAt, double huntAt, double nerve, double rest) {
	public static final StalkProfile TARRIER = new StalkProfile(28, 14, 6, 12, 45, 80, 3, 12);

	/** Dread must fall this far below {@link #closeAt} before a closing stalker loses interest. */
	private static final double CLOSING_SLACK = 10;

	public StalkProfile {
		if (!(0 < closeRange && closeRange < huntRange && huntRange <= watchRange && keepAway < watchRange)) {
			throw new IllegalArgumentException("ranges must narrow from watching to hunting");
		}
		if (!(0 < closeAt && closeAt < huntAt && huntAt <= Dread.MAX)) {
			throw new IllegalArgumentException("hunting must need more dread than closing in");
		}
		if (!(nerve > 0 && rest >= 0)) {
			throw new IllegalArgumentException("nerve must be positive and rest not negative");
		}
	}

	double loseInterestBelow() {
		return closeAt - CLOSING_SLACK;
	}

	/** Beyond this the player has got away. */
	double loseRange() {
		return watchRange * 1.25;
	}
}
