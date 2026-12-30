package com.vailor.stonewake.domain.mossy;

import java.util.Comparator;

/**
 * How much somebody needs healing.
 *
 * @param isOwner whether the healer belongs to them
 * @param health  from 0 to 1
 */
public record Need(boolean isOwner, float health, double distance) {
	/** Its owner, then whoever is worst off, and of two alike the nearer. */
	public static final Comparator<Need> MOST_URGENT_FIRST = Comparator.comparing(Need::isOwner).reversed().thenComparing(Need::health).thenComparing(Need::distance);
}
