package com.vailor.stonewake.domain.obsidian;

/** Left in peace, obsidian closes its own cracks. So slowly that a block of it is still worth having. */
public final class Regrowth {
	/** Ticks from one bit to the next. */
	public static final int EVERY = 100;
	/** Ticks without a scratch before it begins. */
	public static final int CALM_FOR = 200;
	/** So many bits make it whole that was all but gone: five minutes. */
	private static final int BITS = 60;

	private Regrowth() {
	}

	/** Its health after one more bit. */
	public static float after(float health, float full) {
		return Math.min(full, health + full / BITS);
	}

	/** Whether so much more health at once is too much to have grown back: somebody mended it. */
	public static boolean isMore(float gained, float full) {
		return gained > full / BITS * 1.5F;
	}
}
