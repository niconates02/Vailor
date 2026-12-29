package com.vailor.machina.domain.drive;

/**
 * How one part turns compared with another: the same or the other way round, and faster or slower
 * by doublings. Keeping doublings as a whole number keeps long chains of gears exact.
 */
public record Ratio(boolean reversed, int doublings) {
	public static final Ratio SAME = new Ratio(false, 0);
	public static final Ratio REVERSED = new Ratio(true, 0);

	public Ratio then(Ratio next) {
		return new Ratio(reversed != next.reversed, doublings + next.doublings);
	}

	public double applyTo(double speed) {
		return Math.scalb(reversed ? -speed : speed, doublings);
	}

	/** The speed that this ratio turns into {@code speed}. */
	public double undo(double speed) {
		return Math.scalb(reversed ? -speed : speed, -doublings);
	}

	/** Strength needed at the first part for {@code strength} here: twice the speed costs twice the strength. */
	public double strengthAtStart(double strength) {
		return Math.scalb(strength, doublings);
	}

	/** Strength felt here for {@code strength} at the first part. */
	public double strengthHere(double strength) {
		return Math.scalb(strength, -doublings);
	}
}
