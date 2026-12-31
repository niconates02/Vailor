package com.vailor.wilds.dryland.domain;

import java.util.function.IntUnaryOperator;

/**
 * One sandstorm, coming or blowing. Everything about it follows from when it begins and how long it lasts, so the
 * server and every player see the same storm without further messages. All times are in ticks.
 */
public record Sandstorm(long begins, int lasts) {
	/** How long a low wind and drifting grains announce it. */
	public static final int NOTICE = 20 * 20;
	public static final int SHORTEST = 3 * 60 * 20;
	public static final int LONGEST = 6 * 60 * 20;
	/** Between the end of one storm and the start of the next: two and a half to six days. */
	public static final int SOONEST = 60_000;
	public static final int LATEST = 144_000;
	private static final int RISES = 10 * 20;
	private static final int SETTLES = 15 * 20;
	/** How hard it blows just before it begins, where one is a full storm. */
	private static final float BREEZE = 0.2F;

	public enum Phase { FAR_OFF, COMING, BLOWING, OVER }

	/** @param below gives a random number from zero up to, but not including, its argument */
	public static Sandstorm next(long now, IntUnaryOperator below) {
		return new Sandstorm(now + SOONEST + below.applyAsInt(LATEST - SOONEST + 1), SHORTEST + below.applyAsInt(LONGEST - SHORTEST + 1));
	}

	/** One that is announced right now. */
	public static Sandstorm called(long now, int lasts) {
		return new Sandstorm(now + NOTICE, Math.clamp(lasts, SETTLES, LONGEST));
	}

	public Phase phaseAt(long now) {
		return now < begins - NOTICE ? Phase.FAR_OFF : now < begins ? Phase.COMING : now < begins + lasts ? Phase.BLOWING : Phase.OVER;
	}

	/** The same storm, dying down from now on. */
	public Sandstorm settling(long now) {
		return new Sandstorm(begins, (int) Math.min(lasts, now - begins + SETTLES));
	}

	/** From 0, calm, to 1, a full storm. */
	public float strengthAt(long now) {
		return switch (phaseAt(now)) {
			case FAR_OFF, OVER -> 0;
			case COMING -> BREEZE * ease((float) (now - begins + NOTICE) / (NOTICE / 2F));
			case BLOWING -> Math.min(BREEZE + (1 - BREEZE) * ease((float) (now - begins) / RISES), ease((float) (begins + lasts - now) / SETTLES));
		};
	}

	private static float ease(float part) {
		float t = Math.clamp(part, 0, 1);
		return t * t * (3 - 2 * t);
	}
}
