package com.vailor.encore.domain.penguin;

/** How closely a group packs together, and what that does for whoever stands among them. */
public record Huddle(double elbowRoom, int warmFrom) {
	/** Whoever is in may be shoved this much further out before it counts as having left. */
	private static final double SLACK = 1.25;

	public Huddle {
		if (elbowRoom <= 0 || warmFrom < 2) {
			throw new IllegalArgumentException("a huddle needs room and company");
		}
	}

	/** Distance from the middle within which the outermost of so many can still stand. */
	public double radius(int members) {
		return elbowRoom * Math.sqrt(Math.max(1, members));
	}

	/** @param isIn whether it already belongs to the huddle, so that one shove does not end that */
	public boolean isCloseEnough(double fromMiddle, int members, boolean isIn) {
		return fromMiddle <= radius(members) * (isIn ? SLACK : 1);
	}

	public boolean warms(int members) {
		return members >= warmFrom;
	}
}
