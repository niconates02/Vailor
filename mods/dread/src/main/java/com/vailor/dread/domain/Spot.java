package com.vailor.dread.domain;

/** A point in the world, for rules that aim at a place rather than at a player. */
public record Spot(double x, double y, double z) {
	public double distanceTo(Spot other) {
		return Math.sqrt((x - other.x) * (x - other.x) + (y - other.y) * (y - other.y) + (z - other.z) * (z - other.z));
	}

	/** The place this much of the way to another, from 0 to 1. */
	public Spot towards(Spot other, double part) {
		return new Spot(x + (other.x - x) * part, y + (other.y - y) * part, z + (other.z - z) * part);
	}

	/** Leaves out height: what matters for reaching a spot from below it. */
	public double levelDistanceTo(Spot other) {
		return Math.hypot(x - other.x, z - other.z);
	}
}
