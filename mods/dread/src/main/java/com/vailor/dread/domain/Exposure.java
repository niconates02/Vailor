package com.vailor.dread.domain;

import java.util.Collection;
import java.util.Comparator;

/**
 * Everything about a player's surroundings that moves their dread.
 *
 * @param steadied they sit by a light that nothing puts out
 */
public record Exposure(Presence presence, boolean lit, boolean steadied) {
	public static Exposure to(Collection<Presence> presences, boolean lit) {
		return to(presences, lit, false);
	}

	/** Only the worst threat counts, so a crowd of monsters cannot fill the meter at once. */
	public static Exposure to(Collection<Presence> presences, boolean lit, boolean steadied) {
		Presence worst = presences.stream().max(Comparator.comparingDouble(Presence::weight)).orElse(Presence.NONE);
		return new Exposure(worst, lit, steadied);
	}

	public boolean isSafe() {
		return presence.weight() == 0;
	}
}
