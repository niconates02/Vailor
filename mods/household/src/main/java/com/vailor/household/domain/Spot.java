package com.vailor.household.domain;

/** One block's place in a world. */
public record Spot(int x, int y, int z) {
	public double distanceTo(Spot other) {
		return Math.sqrt(squaredDistanceTo(other));
	}

	public double squaredDistanceTo(Spot other) {
		double dx = x - other.x, dy = y - other.y, dz = z - other.z;
		return dx * dx + dy * dy + dz * dz;
	}
}
