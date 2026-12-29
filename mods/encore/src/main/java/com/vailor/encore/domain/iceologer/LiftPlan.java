package com.vailor.encore.domain.iceologer;

import java.util.OptionalInt;

/** How high over its victim the ice can hang. Under a low roof it cannot, so shelter is safe. */
public final class LiftPlan {
	/** Of clear air above the feet of the victim. */
	public static final int LOWEST = 5;
	public static final int HIGHEST = 7;

	private LiftPlan() {
	}

	/** @param clear clear blocks above the feet of the victim */
	public static OptionalInt height(int clear) {
		return clear < LOWEST ? OptionalInt.empty() : OptionalInt.of(Math.min(clear, HIGHEST));
	}
}
