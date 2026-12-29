package com.vailor.dread.domain;

/** How frightened one player is, from 0 (calm) to 100. Immutable. */
public record Dread(double value) {
	public static final double MAX = 100;
	public static final Dread CALM = new Dread(0);

	/** Gained per second beside a threat, fading to nothing at the edge of its reach. */
	static final double RISE_NEAR = 1.0;
	/** Gained per second on top of that while the threat is in plain view. */
	static final double RISE_SEEN = 2.0;
	/** Light takes the edge off a threat but does not cancel it. */
	static final double LIT_RISE_FACTOR = 0.5;
	/** Lost per second with no threat about. Light is what really calms a player. */
	static final double FALL_IN_LIGHT = 2.0;
	static final double FALL_IN_DARK = 0.25;
	/** Beside a steadfast candle it is lost this many times as fast. */
	static final double STEADIED_FALL_FACTOR = 2.5;

	/** Taken away by a comforting meal the player is not yet tired of. */
	static final double COMFORT_OF_A_MEAL = 25;

	public Dread {
		value = Double.isNaN(value) ? 0 : Math.clamp(value, 0, MAX);
	}

	public boolean isAtLeast(double threshold) {
		return value >= threshold;
	}

	public Dread comforted(int benefitPercent) {
		return new Dread(value - COMFORT_OF_A_MEAL * Math.clamp(benefitPercent, 0, 100) / 100);
	}

	/** Dread after living through {@code exposure} for {@code seconds}. */
	public Dread after(Exposure exposure, double seconds) {
		if (seconds < 0) {
			throw new IllegalArgumentException("time runs forward: " + seconds);
		}
		return new Dread(value + ratePerSecond(exposure) * seconds);
	}

	private static double ratePerSecond(Exposure exposure) {
		if (exposure.isSafe()) {
			return -(exposure.lit() ? FALL_IN_LIGHT : FALL_IN_DARK) * (exposure.steadied() ? STEADIED_FALL_FACTOR : 1);
		}
		double rise = exposure.presence().nearness() * RISE_NEAR + (exposure.presence().seen() ? RISE_SEEN : 0);
		return exposure.lit() ? rise * LIT_RISE_FACTOR : rise;
	}
}
