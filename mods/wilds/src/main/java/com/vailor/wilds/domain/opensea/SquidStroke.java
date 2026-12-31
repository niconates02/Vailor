package com.vailor.wilds.domain.opensea;

/**
 * How a great squid swims: it opens its arms slowly, claps them together, shoots forward and glides until it is
 * nearly still. A whole stroke runs from 0 to 1.
 */
public final class SquidStroke {
	private static final double CLAPS_AT = 0.35;
	private static final double CLOSED_AT = 0.5;
	private static final double SLOWEST = 0.3;
	private static final double PUSH = 3.2;
	private static final double FADES = 5;

	private SquidStroke() {
	}

	/**
	 * Where in its stroke a squid is.
	 *
	 * @param lasts ticks for a whole stroke
	 * @param phase 0 to 1, so that two of them do not beat together
	 */
	public static double at(double time, double lasts, double phase) {
		return (time % (lasts * 1000) / lasts + phase) % 1;
	}

	/** How far the arms are open, 0 to 1. */
	public static double open(double stroke) {
		if (stroke >= CLOSED_AT) {
			return 0;
		}
		return stroke < CLAPS_AT ? 0.5 - 0.5 * Math.cos(stroke / CLAPS_AT * Math.PI)
				: 0.5 + 0.5 * Math.cos((stroke - CLAPS_AT) / (CLOSED_AT - CLAPS_AT) * Math.PI);
	}

	/** Speed as a multiple of its usual one. */
	public static double pace(double stroke) {
		return stroke < CLAPS_AT ? SLOWEST : Math.max(SLOWEST, PUSH * Math.exp((CLAPS_AT - stroke) * FADES));
	}
}
