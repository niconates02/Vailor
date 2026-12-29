package com.vailor.wilds.plants.domain;

/** What a cut aloe leaf does. It treats burns and nothing else, so it is never wasted on other wounds. */
public final class BurnSalve {
	/** How long after the last burn the skin still needs treating. */
	public static final int FRESH_BURN_TICKS = 200;
	private static final int SOOTHING_TICKS = 100;
	private static final int SOOTHING_TICKS_WHILE_BURNING = 60;

	private BurnSalve() {
	}

	/** @param ticksSinceBurn ticks since fire last hurt the patient, or -1 if it has not */
	public static Treatment treat(boolean burning, int ticksSinceBurn) {
		if (burning) {
			return new Treatment(true, SOOTHING_TICKS_WHILE_BURNING);
		}
		boolean fresh = ticksSinceBurn >= 0 && ticksSinceBurn <= FRESH_BURN_TICKS;
		return fresh ? new Treatment(false, SOOTHING_TICKS) : Treatment.NONE;
	}

	/** @param healingTicks how long the patient regenerates */
	public record Treatment(boolean putsOutFire, int healingTicks) {
		public static final Treatment NONE = new Treatment(false, 0);

		public boolean helps() {
			return putsOutFire || healingTicks > 0;
		}
	}
}
