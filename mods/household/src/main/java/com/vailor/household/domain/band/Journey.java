package com.vailor.household.domain.band;

import com.vailor.household.domain.Spot;
import java.util.UUID;

/**
 * Where a band is going. Each of them knows it, so that it does not matter who leads.
 *
 * @param band    who belongs together
 * @param haunt   the kind of land they came to
 * @param party   how many they were when they set out
 * @param start   where they came to it
 * @param heading in radians, as sines and cosines take it: 0 is east, a quarter turn is south
 * @param stay    for how long they stay once a player has come near
 * @param leaves  the game's own time at which they go for good, or {@link #UNMET}
 */
public record Journey(UUID band, Haunt haunt, Party party, Spot start, double heading, long stay, long leaves) {
	/** Nobody has come near yet. Until then their days do not count. */
	public static final long UNMET = Long.MAX_VALUE;

	public Journey towards(double heading) {
		return new Journey(band, haunt, party, start, heading, stay, leaves);
	}

	public Journey met(long time) {
		return leaves == UNMET ? new Journey(band, haunt, party, start, heading, stay, time + stay) : this;
	}

	public boolean isMet() {
		return leaves != UNMET;
	}

	public boolean isOver(long time) {
		return time >= leaves;
	}

	/** They do not go farther from where they came. */
	public boolean leadsTo(double x, double z) {
		return Math.hypot(x - start.x(), z - start.z()) <= haunt.roams();
	}

	/** The way back, for when they have come to the end of the land they know. */
	public double back(double x, double z) {
		return Math.atan2(start.z() - z, start.x() - x);
	}
}
