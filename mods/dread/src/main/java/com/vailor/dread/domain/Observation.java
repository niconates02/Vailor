package com.vailor.dread.domain;

/**
 * What a stalker knows at one moment.
 *
 * @param distance   blocks to the player
 * @param lookedAt   the player has the stalker in view
 * @param dread      how frightened that player is
 * @param repelled   the stalker stands where it cannot bear to be: in daylight or on protected ground
 * @param sheltered  the player is on protected ground
 */
public record Observation(double distance, boolean lookedAt, Dread dread, boolean repelled, boolean sheltered) {
}
