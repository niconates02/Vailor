package com.vailor.dread.domain;

/**
 * What a procession knows at one moment.
 *
 * @param roadEnds    nothing lies ahead that it can walk on, or nobody is near enough to see it
 * @param isDay       the night is over
 * @param hasOffender whoever it turned to is still there to be followed
 * @param offenderSafe they stand in water or on protected ground
 */
public record Passage(boolean roadEnds, boolean isDay, boolean hasOffender, boolean offenderSafe) {
}
