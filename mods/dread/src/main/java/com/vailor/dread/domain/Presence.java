package com.vailor.dread.domain;

/**
 * One frightening thing as one player experiences it. Any creature can produce this: a disguised
 * one simply reports {@code seen = false} until the player has reason to know what it is.
 *
 * @param nearness 0 at the edge of its reach, 1 when touching the player
 */
public record Presence(double nearness, boolean seen) {
	public static final Presence NONE = new Presence(0, false);

	public Presence {
		nearness = Double.isNaN(nearness) ? 0 : Math.clamp(nearness, 0, 1);
	}

	public static Presence at(double distance, double reach, boolean seen) {
		return distance >= reach ? NONE : new Presence(1 - distance / reach, seen);
	}

	double weight() {
		return nearness * Dread.RISE_NEAR + (seen ? Dread.RISE_SEEN : 0);
	}
}
