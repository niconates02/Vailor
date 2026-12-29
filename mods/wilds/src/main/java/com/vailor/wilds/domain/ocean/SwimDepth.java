package com.vailor.wilds.domain.ocean;

/** Where a very large swimmer keeps itself between the surface and the sea floor. Heights are for its underside. */
public record SwimDepth(double surface, double floor, double height) {
	private static final double CLEARANCE = 1.5;

	/** Its back just out of the water. */
	public double breathing() {
		return surface - height + 0.4;
	}

	/** This far under, but never closer to the floor than it can turn. In shallow water, in the middle. */
	public double cruising(double below) {
		double lowest = floor + CLEARANCE;
		double highest = surface - height;
		return lowest >= highest ? (floor + highest) / 2 : Math.max(lowest, highest - below);
	}

	/** Whether it fits here at all with room to rise and sink. */
	public boolean isRoomy() {
		return surface - floor >= height + CLEARANCE;
	}
}
