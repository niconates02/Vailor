package com.vailor.dread.domain;

/** One block's worth of room. */
public record Cell(int x, int y, int z) {
	public double distanceTo(Cell other) {
		return Math.sqrt((double) (x - other.x) * (x - other.x) + (double) (y - other.y) * (y - other.y) + (double) (z - other.z) * (z - other.z));
	}
}
