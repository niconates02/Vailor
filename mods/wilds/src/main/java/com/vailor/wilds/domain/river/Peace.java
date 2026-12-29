package com.vailor.wilds.domain.river;

/** Nothing stays angry beside a capybara, except about a blow it has just been dealt. */
public final class Peace {
	/** Blocks around a capybara. */
	public static final double REACHES = 8;
	/** Ticks a blow is remembered. */
	static final int SMARTS_FOR = 200;

	private Peace() {
	}

	/**
	 * @param distance    from the angry animal to the capybara
	 * @param sinceStruck ticks since its target last hurt it, or a very large number if it never did
	 */
	public static boolean calms(double distance, long sinceStruck) {
		return distance <= REACHES && sinceStruck > SMARTS_FOR;
	}
}
