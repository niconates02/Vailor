package com.vailor.stonewake.domain.clay;

/**
 * Places as seen from a gate: how deep behind it, and how far to the side of the straight way through.
 *
 * @param x the middle of the gate
 * @param inX with {@code inZ} one step inwards, along one axis
 */
public record Gateway(double x, double z, int inX, int inZ) {
	/** Below zero in front of the gate, above it behind. */
	public double depth(double atX, double atZ) {
		return (atX - x) * inX + (atZ - z) * inZ;
	}

	public double aside(double atX, double atZ) {
		return (atZ - z) * inX - (atX - x) * inZ;
	}

	public double toX(double depth, double aside) {
		return x + inX * depth - inZ * aside;
	}

	public double toZ(double depth, double aside) {
		return z + inZ * depth + inX * aside;
	}
}
