package com.vailor.dread.domain;

/**
 * What a disguised creature knows at one moment.
 *
 * @param distance  blocks to the player, infinite when there is none
 * @param watched   any player at all has the creature in view
 * @param dread     how frightened its player is
 * @param daylight  it is day, wherever the two of them stand
 * @param repelled  the creature stands on protected ground
 * @param sheltered the player stands on protected ground
 */
public record Encounter(double distance, boolean watched, Dread dread, boolean daylight, boolean repelled, boolean sheltered) {
	/** Nobody near enough to matter, though someone may still see it from further off. */
	public static Encounter withNobody(boolean watched, boolean daylight, boolean repelled) {
		return new Encounter(Double.POSITIVE_INFINITY, watched, Dread.CALM, daylight, repelled, false);
	}

	boolean hasPlayer() {
		return distance < Double.POSITIVE_INFINITY;
	}
}
