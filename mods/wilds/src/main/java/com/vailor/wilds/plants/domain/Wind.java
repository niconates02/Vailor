package com.vailor.wilds.plants.domain;

/** The day's wind, as a direction of length one. Everything loose drifts the same way until tomorrow. */
public record Wind(double x, double z) {
	private static final double GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5));

	/** Turning by the golden angle keeps following days well apart and never settles into a pattern. */
	public static Wind onDay(long day) {
		double angle = (day * GOLDEN_ANGLE) % (2 * Math.PI);
		return new Wind(Math.cos(angle), Math.sin(angle));
	}
}
