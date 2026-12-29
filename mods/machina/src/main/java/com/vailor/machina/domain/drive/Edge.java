package com.vailor.machina.domain.drive;

/**
 * One end of a belt: the side it looks to and how many blocks higher than its own block it is there.
 * Two belts whose ends meet run as one.
 */
public record Edge(Side side, int rise) {
}
