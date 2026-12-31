package com.vailor.wilds.domain.drylife;

/**
 * A leap from one ledge to another, by the way things fall in this game.
 *
 * @param up    blocks a tick upwards at the start
 * @param ahead blocks a tick forwards at the start
 * @param ticks until it lands
 */
public record Leap(double up, double ahead, int ticks) {
	public static final double HIGHEST = 2;
	public static final double FARTHEST = 5;
	private static final double GRAVITY = 0.08;
	private static final double DRAG_DOWN = 0.98;
	private static final double DRAG_AHEAD = 0.91;
	/** What the ground still takes from the first tick. */
	private static final double PUSH_OFF = 0.6;
	/** How far above the ledge it passes at the top. */
	private static final double TO_SPARE = 0.6;

	/** @param rise blocks up to the ledge; below 0 for one farther down */
	public static Leap over(double far, double rise) {
		if (rise > HIGHEST || far > FARTHEST || far <= 0) {
			throw new IllegalArgumentException("no animal leaps " + far + " far and " + rise + " high");
		}
		double up = 0.3;
		while (top(up) < Math.max(rise, 0) + TO_SPARE) {
			up += 0.01;
		}
		int ticks = 0;
		double height = 0;
		for (double speed = up; speed > 0 || height > rise; speed = (speed - GRAVITY) * DRAG_DOWN) {
			height += speed;
			ticks++;
		}
		return new Leap(up, far / reach(ticks), ticks);
	}

	private static double top(double up) {
		double height = 0;
		for (double speed = up; speed > 0; speed = (speed - GRAVITY) * DRAG_DOWN) {
			height += speed;
		}
		return height;
	}

	/** How far one block a tick at the start carries it. */
	private static double reach(int ticks) {
		double far = 0;
		double speed = 1;
		for (int i = 0; i < ticks; i++) {
			far += speed;
			speed *= DRAG_AHEAD * (i == 0 ? PUSH_OFF : 1);
		}
		return far;
	}
}
