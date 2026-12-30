package com.vailor.dread.domain;

/**
 * What a wight knows at one moment.
 *
 * @param distance  blocks to its player, infinite when there is none
 * @param seen      any player at all has it in view
 * @param met       somebody it may hunt stands before it, with nothing in between
 * @param dread     how frightened its player is
 * @param sheltered its player is where it does not go: in good light, in a house, or out of the forest
 * @param exposed   it stands in such light itself
 * @param hallowed  one of the two stands on protected ground
 * @param cutOff    there is no way to its player
 * @param believable whoever it imitates is still somewhere else
 */
public record Prowling(double distance, boolean seen, boolean met, Dread dread, boolean sheltered, boolean exposed, boolean hallowed,
		boolean cutOff, boolean believable) {
	boolean hasPlayer() {
		return distance < Double.POSITIVE_INFINITY;
	}
}
