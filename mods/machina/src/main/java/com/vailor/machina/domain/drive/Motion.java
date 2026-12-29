package com.vailor.machina.domain.drive;

/**
 * How one part moves from a moment on. Enough to draw it at any later time, so it only has to be
 * sent when it changes.
 *
 * @param speed turns a minute, 0 unless turning
 * @param angle degrees at the moment {@code since}
 * @param fault whether the trouble that jammed the train is here
 */
public record Motion(DriveState state, double speed, double angle, long since, boolean fault) {
	/** One turn a minute, in degrees a tick. */
	public static final double DEGREES_PER_TICK = 360.0 / 60 / 20;
	/** Angles start again after this many degrees: whole turns even for a part geared down many times. */
	private static final double WRAP = 360.0 * 1024;
	public static final Motion STILL = new Motion(DriveState.STILL, 0, 0, 0, false);

	public double angleAt(double time) {
		return (angle + speed * DEGREES_PER_TICK * (time - since)) % WRAP;
	}

	/** Whether someone who was told {@code this} already sees what {@code next} says. */
	public boolean looksLike(Motion next) {
		if (state != next.state || speed != next.speed || fault != next.fault) {
			return false;
		}
		double apart = Math.abs(angleAt(next.since) - next.angle) % 360;
		return Math.min(apart, 360 - apart) < 0.01;
	}
}
