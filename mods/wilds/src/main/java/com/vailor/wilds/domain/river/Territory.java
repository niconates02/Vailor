package com.vailor.wilds.domain.river;

/**
 * A hippo and one intruder. It gapes first, long enough to back away from. Only someone who is still
 * there afterwards is charged, once, and then it has made its point.
 */
public final class Territory {
	public enum Phase {
		GAPING,
		CHARGING,
		/** They left, or it has made its point. */
		OVER
	}

	/** Blocks. Closer than this is too close. */
	public static final double TOO_CLOSE = 7;
	public static final double TOO_CLOSE_TO_A_CALF = 11;
	static final int GAPES_FOR = 70;
	/** Even someone who hits it gets this much warning. */
	static final int GAPES_WHEN_STRUCK = 25;
	static final int CHARGES_FOR = 140;
	/** A charge is not kept up further than this past the line. */
	static final double CHASES = 9;

	private final double limit;
	private final boolean struck;
	private Phase phase = Phase.GAPING;
	private int ticks;

	/**
	 * @param limit  one of the distances above
	 * @param struck the intruder has hurt it, so walking away is no longer enough
	 */
	public Territory(double limit, boolean struck) {
		this.limit = limit;
		this.struck = struck;
	}

	public Phase phase() {
		return phase;
	}

	/** One tick passes. */
	public Phase tick(double distance) {
		ticks++;
		switch (phase) {
			case GAPING -> {
				if (ticks >= (struck ? GAPES_WHEN_STRUCK : GAPES_FOR)) {
					become(struck || distance <= limit ? Phase.CHARGING : Phase.OVER);
				}
			}
			case CHARGING -> {
				if (ticks >= CHARGES_FOR || distance > limit + CHASES) {
					become(Phase.OVER);
				}
			}
			case OVER -> {
			}
		}
		return phase;
	}

	/** One blow is the whole punishment. */
	public void madeItsPoint() {
		become(Phase.OVER);
	}

	private void become(Phase next) {
		phase = next;
		ticks = 0;
	}
}
