package com.vailor.wilds.domain.opensea;

/**
 * How a jellyfish gets about: the bell closes quickly, which lifts it a little, and opens slowly while it
 * sinks. The rest is the current, the same for all of them, so that a swarm stays a swarm. Times are in game
 * ticks, distances in blocks for each tick, and a full beat is a full circle.
 */
public final class Drift {
	/** Radians of a beat for each tick. The model moves by the same number. */
	public static final double BEAT_SPEED = 0.09;
	private static final double CIRCLE = 2 * Math.PI;
	private static final double CLOSING = 0.3;
	private static final double LIFT = 0.075;
	private static final double SINK = 0.012;
	private static final double LAZY = 0.35;
	private static final double CURRENT = 0.022;
	/** The current turns all the way round in this time, so it carries nobody far. */
	private static final double CURRENT_TURNS_IN = 9000;
	/** After so many beats everything that hangs on the beat has come round. */
	private static final int ALL_ROUND = 10;

	private Drift() {
	}

	/** Where in its beat a jellyfish is. Counts through ten beats and starts again. */
	public static double beat(double time, double phase) {
		return (time * BEAT_SPEED + phase) % (ALL_ROUND * CIRCLE);
	}

	/** Upwards if above 0. One that has no need to rise puts little into its beat and sinks on the whole. */
	public static double climb(double beat, boolean rising) {
		double at = beat % CIRCLE / CIRCLE;
		return at >= CLOSING ? -SINK : Math.sin(at / CLOSING * Math.PI) * LIFT * (rising ? 1 : LAZY);
	}

	/**
	 * How far the current goes east.
	 *
	 * @param aside radians by which this one is turned out of the current
	 */
	public static double east(double time, double aside) {
		return Math.cos(time % CURRENT_TURNS_IN / CURRENT_TURNS_IN * CIRCLE + aside) * CURRENT;
	}

	/** How far the current goes south. */
	public static double south(double time, double aside) {
		return Math.sin(time % CURRENT_TURNS_IN / CURRENT_TURNS_IN * CIRCLE + aside) * CURRENT;
	}
}
