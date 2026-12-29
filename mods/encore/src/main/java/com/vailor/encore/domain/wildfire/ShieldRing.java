package com.vailor.encore.domain.wildfire;

/** The four shields of a wildfire. Each takes its own beating: what is left of a blow never reaches the next one. */
public final class ShieldRing {
	public enum Blow { HELD, BROKE, BROKE_THE_LAST }

	public static final int COUNT = 4;
	/** Two blows of a diamond sword, or one of a good axe. */
	public static final float STRENGTH = 10;
	/** Left in peace for this long it begins to mend them. */
	static final int MENDS_AFTER = 600;
	static final int TICKS_TO_MEND = 100;

	private int left;
	private float worn;
	private int calm;

	public ShieldRing(int left) {
		this.left = Math.clamp(left, 0, COUNT);
	}

	public int left() {
		return left;
	}

	/** Only while {@link #left} is above 0. */
	public Blow take(float damage) {
		calm = 0;
		worn += damage;
		if (worn < STRENGTH) {
			return Blow.HELD;
		}
		worn = 0;
		left = Math.max(0, left - 1);
		return left == 0 ? Blow.BROKE_THE_LAST : Blow.BROKE;
	}

	/** @return whether a shield came back */
	public boolean rest(boolean fighting) {
		calm = fighting ? 0 : calm + 1;
		if (left >= COUNT || calm < MENDS_AFTER + TICKS_TO_MEND) {
			return false;
		}
		calm = MENDS_AFTER;
		worn = 0;
		left++;
		return true;
	}
}
