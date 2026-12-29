package com.vailor.dread.domain;

/** What a frightened player notices of themselves. Each part comes in slowly, one after the other, as dread rises. */
public record Unease(Dread dread, Feeling feeling) {
	static final double EDGES_FROM = 20;
	static final double HEART_FROM = 35;
	static final double BREATH_FROM = 50;
	static final double HEARS_FROM = 60;

	/** Never so dark that something in a corner is hidden. */
	static final double DARKEST = 0.55;
	public static final int FROST_RINGS = 4;
	private static final double RING_FROM = 0.1;
	private static final double BETWEEN_RINGS = 0.2;
	private static final double RING_TAKES = 0.3;
	private static final double LOUDEST = 0.7;
	private static final double QUIETEST = 0.15;
	private static final double GENTLY = 0.5;
	private static final int SLOW_HEART = 40;
	private static final int FAST_HEART = 17;

	/** 0 to {@link #DARKEST}: how much of the light at the edge of the picture is gone. */
	public double edges() {
		return DARKEST * above(EDGES_FROM) * strength();
	}

	/**
	 * Darkness cannot be seen in the dark, so frost comes in from the rim with it, ring by ring. 0 to 1: how much of one ring there is.
	 *
	 * @param edges how dark the edges are by now
	 * @param ring  0 is the outermost
	 */
	public static double frost(double edges, int ring) {
		double there = Math.clamp((edges / DARKEST - RING_FROM - ring * BETWEEN_RINGS) / RING_TAKES, 0, 1);
		// The first of it is only half noticed.
		return ring == 0 ? there * there : there;
	}

	/** 0 is silence. */
	public double heartbeat() {
		return dread.isAtLeast(HEART_FROM) ? (QUIETEST + (LOUDEST - QUIETEST) * above(HEART_FROM)) * strength() : 0;
	}

	public int ticksBetweenBeats() {
		return (int) Math.round(SLOW_HEART + (FAST_HEART - SLOW_HEART) * above(HEART_FROM));
	}

	/** Their breath shows, as if it were cold. */
	public boolean seesBreath() {
		return feeling != Feeling.OFF && dread.isAtLeast(BREATH_FROM);
	}

	/** Things that are not there. Only for who wants all of it. */
	public boolean hearsThings() {
		return feeling == Feeling.FULL && dread.isAtLeast(HEARS_FROM);
	}

	private double above(double from) {
		return Math.clamp((dread.value() - from) / (Dread.MAX - from), 0, 1);
	}

	private double strength() {
		return switch (feeling) {
			case FULL -> 1;
			case GENTLE -> GENTLY;
			case OFF -> 0;
		};
	}
}
