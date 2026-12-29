package com.vailor.kingdom.domain;

/** The place of one block. */
public record Spot(int x, int y, int z) {
	public Spot offset(int dx, int dy, int dz) {
		return new Spot(x + dx, y + dy, z + dz);
	}

	public Spot above() {
		return offset(0, 1, 0);
	}

	public Spot below() {
		return offset(0, -1, 0);
	}

	public double distanceTo(Spot other) {
		return Math.sqrt(squaredDistanceTo(other));
	}

	public double squaredDistanceTo(Spot other) {
		double dx = x - other.x, dy = y - other.y, dz = z - other.z;
		return dx * dx + dy * dy + dz * dz;
	}

	/** Distance along the ground, ignoring height. */
	public double flatDistanceTo(Spot other) {
		return Math.hypot(x - other.x, z - other.z);
	}
}
