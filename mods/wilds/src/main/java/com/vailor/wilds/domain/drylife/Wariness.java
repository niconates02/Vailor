package com.vailor.wilds.domain.drylife;

/** How a wild dog takes to people: it looks from afar, leaves when they come closer, and bites only where there is no way out. */
public enum Wariness {
	AT_EASE,
	WATCHES,
	LEAVES;

	public static final double SEES = 18;
	public static final double TOO_CLOSE = 9;
	/** Somebody who creeps comes three times as close. */
	private static final double CREEPING = 3;
	/** Ticks in which a blow is answered or never. */
	private static final int REMEMBERS = 100;

	public static Wariness of(double distance, boolean creeping) {
		double seems = creeping ? distance * CREEPING : distance;
		return seems < TOO_CLOSE ? LEAVES : seems < SEES ? WATCHES : AT_EASE;
	}

	/**
	 * One bite for a blow, and only if it cannot run or will not leave its pups.
	 *
	 * @param sinceStruck ticks since the blow
	 * @param answered    whether it has already bitten for this one
	 */
	public static boolean bitesBack(int sinceStruck, boolean answered, boolean cornered, boolean pupsClose) {
		return sinceStruck >= 0 && sinceStruck < REMEMBERS && !answered && (cornered || pupsClose);
	}
}
