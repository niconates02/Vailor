package com.vailor.wilds.domain.drylife;

/**
 * When something on the ground counts as left behind.
 *
 * @param lies  ticks it must have lain there
 * @param alone blocks around it without people
 */
public record Leftovers(int lies, double alone) {
	/** @param nearestPerson blocks to whoever is nearest to it */
	public boolean isLeft(int lying, double nearestPerson) {
		return lying >= lies && nearestPerson >= alone;
	}
}
