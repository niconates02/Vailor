package com.vailor.encore.domain.wildfire;

/** A low ring of fire that runs outward over the ground. Whoever is in the air when it passes is not touched. */
public final class RingWave {
	public static final double REACH = 7;
	/** Blocks a tick: from the middle to the edge in just under a second. */
	public static final double SPEED = 0.4;
	/** Half the width of a grown player, who is touched at the edges as well. */
	private static final double BODY = 0.3;
	/** Of the feet above the ground. A jump clears it for eight ticks. */
	public static final double HEIGHT = 0.45;
	private static final double DEPTH = 1.6;

	private double radius;

	public void tick() {
		radius += SPEED;
	}

	public double radius() {
		return radius;
	}

	public boolean isSpent() {
		return radius > REACH;
	}

	/**
	 * @param distance level distance from the middle
	 * @param feet height of the feet above where the wave began
	 */
	public boolean touches(double distance, double feet) {
		return !isSpent() && distance <= radius + BODY && distance > radius - SPEED - BODY && feet < HEIGHT && feet > -DEPTH;
	}
}
