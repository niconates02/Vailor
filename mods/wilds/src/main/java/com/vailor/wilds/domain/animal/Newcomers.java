package com.vailor.wilds.domain.animal;

/** When a herd moves into land that has room for it, such as land from before these animals were in the world. */
public final class Newcomers {
	/** No herd comes while so many wild ones already live {@link #AROUND} somebody. New land has about as many. */
	public static final int ENOUGH = 12;
	public static final int AROUND = 96;
	/** Out of sight or nearly so, and not as far as land that is asleep. */
	public static final int NEAREST = 40;
	public static final int FARTHEST = 96;
	/** Nor to anybody's doorstep: many of them eat chickens. */
	public static final int FROM_A_BED = 48;
	/** Inside this angle from where somebody looks they would see it appear. The cosine of 60 degrees. */
	private static final double IN_VIEW = 0.5;

	private Newcomers() {
	}

	public static boolean isRoom(int living) {
		return living < ENOUGH;
	}

	/** Whether somebody who looks along the first arrow sees what lies at the end of the second. Both are flat; the first is one long. */
	public static boolean isInView(double lookX, double lookZ, double toX, double toZ) {
		return lookX * toX + lookZ * toZ > IN_VIEW * Math.hypot(toX, toZ);
	}
}
