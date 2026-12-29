package com.vailor.wilds.domain.animal;

/** How far blood carries in water: a scratch is a local matter, a badly hurt swimmer calls from afar. */
public record BloodScent(double nearest, double farthest) {
	/** Losing less than this share of health leaves no trail. */
	static final double SCRATCH = 0.05;

	/** Blocks at which a swimmer that has lost this share of its health is noticed. 0 when it is not bleeding. */
	public double reach(double healthLost) {
		if (Double.isNaN(healthLost) || healthLost < SCRATCH) {
			return 0;
		}
		return nearest + (farthest - nearest) * Math.min(1, healthLost);
	}

	/** Strength of the smell, 0 to 1. The strongest is followed first. */
	public double strength(double healthLost, double distance) {
		double reach = reach(healthLost);
		return reach <= 0 ? 0 : Math.clamp(1 - distance / reach, 0.0, 1.0);
	}
}
