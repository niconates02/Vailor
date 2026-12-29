package com.vailor.core.published;

import java.util.Objects;

/** Game-free position used in published events. {@code dimension} is an id such as minecraft:overworld. */
public record WorldPosition(String dimension, double x, double y, double z) {
	public WorldPosition {
		Objects.requireNonNull(dimension, "dimension");
	}

	public double distanceSquaredTo(WorldPosition other) {
		if (!dimension.equals(other.dimension)) {
			return Double.POSITIVE_INFINITY;
		}
		double dx = x - other.x, dy = y - other.y, dz = z - other.z;
		return dx * dx + dy * dy + dz * dz;
	}
}
