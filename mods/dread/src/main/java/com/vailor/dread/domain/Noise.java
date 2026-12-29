package com.vailor.dread.domain;

/**
 * One sound, as something that only listens gets it: a place and a loudness, and nothing about who
 * made it.
 *
 * @param reach how far away it can still be heard, in blocks
 */
public record Noise(Spot where, double reach) {
	/** Louder than this makes nobody any surer. */
	private static final double LOUDEST = 32;
	/** Water carries sound further than air. */
	private static final double THROUGH_WATER = 1.5;

	public Noise {
		if (!(reach > 0)) {
			throw new IllegalArgumentException("a noise must reach somewhere");
		}
	}

	public static Noise inWater(Spot where, double reach) {
		return new Noise(where, reach * THROUGH_WATER);
	}

	/** From 0, out of earshot, to 1 for the loudest thing there is, right on top of the listener. */
	double clarityAt(Spot listener) {
		double distance = listener.distanceTo(where);
		return distance >= reach ? 0 : (1 - distance / reach) * Math.min(reach, LOUDEST) / LOUDEST;
	}
}
