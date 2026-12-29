package com.vailor.arcana.domain.ritual;

/** A place relative to the altar: x is east, y is up, z is south. */
public record Offset(int x, int y, int z) {
	public static final Offset ALTAR = new Offset(0, 0, 0);
}
