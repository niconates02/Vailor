package com.vailor.machina.domain.drive;

/** When a turning mill creaks: twice a turn, as each pair of arms passes the top, so a faster mill creaks more often. */
public final class Creak {
	private static final double DEGREES_APART = 180;
	/** The speed at which the sound has its natural height. */
	private static final double PLAIN_SPEED = 40;

	private Creak() {
	}

	/** Whether the wheel passes a place where it creaks on its way from one angle to the other. */
	public static boolean between(double before, double after) {
		return Math.floor(before / DEGREES_APART) != Math.floor(after / DEGREES_APART);
	}

	/** Slow wheels groan low, fast ones squeak. */
	public static float pitch(double speed) {
		return (float) Math.clamp(0.4 + Math.abs(speed) / PLAIN_SPEED, 0.5, 1.4);
	}
}
