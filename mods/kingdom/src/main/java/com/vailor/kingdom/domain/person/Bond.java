package com.vailor.kingdom.domain.person;

/**
 * How one person feels about another.
 *
 * @param warmth from -1 (hates) to 1 (devoted)
 * @param familiarity from 0 (a stranger) to 1
 */
public record Bond(double warmth, double familiarity) {
	public static final Bond STRANGER = new Bond(0, 0);
	private static final double FRIEND_FROM = 0.4;
	private static final double DISLIKE_BELOW = -0.25;
	private static final double CLOSE_FROM = 0.7;
	private static final double CLOSE_KNOWS = 0.5;

	public Bond {
		warmth = Double.isNaN(warmth) ? 0 : Math.clamp(warmth, -1, 1);
		familiarity = Double.isNaN(familiarity) ? 0 : Math.clamp(familiarity, 0, 1);
	}

	/** Feelings change less the stronger they already are. */
	Bond changed(double by, double met) {
		double room = by > 0 ? 1 - warmth : 1 + warmth;
		return new Bond(warmth + by * Math.min(1, room), familiarity + met * (1 - familiarity));
	}

	public boolean isFriend() {
		return warmth >= FRIEND_FROM;
	}

	/** A friend among friends: very fond of them, and for good reason. */
	public boolean isClose() {
		return warmth >= CLOSE_FROM && familiarity >= CLOSE_KNOWS;
	}

	public boolean isDisliked() {
		return warmth <= DISLIKE_BELOW;
	}

	/** How much this person's death would weigh, from 0 to 1. */
	public double closeness() {
		return Math.clamp(0.4 * familiarity + 0.8 * Math.max(0, warmth), 0, 1);
	}
}
