package com.vailor.wilds.domain.river;

/** A snapping turtle and somebody's leg. It hisses with its mouth open first; one bite, or a step back, ends it. */
public final class Snap {
	public enum Phase {
		HISSING,
		SNAPPING,
		OVER
	}

	/** Blocks. Only someone practically standing on it is in danger. */
	public static final double TOO_CLOSE = 2;
	/** A second and a half. */
	static final int HISSES_FOR = 30;
	static final int SNAPS_FOR = 15;

	private Phase phase = Phase.HISSING;
	private int ticks;

	public Phase phase() {
		return phase;
	}

	/** One tick passes. */
	public Phase tick(double distance) {
		ticks++;
		if (phase == Phase.OVER || distance > TOO_CLOSE) {
			phase = Phase.OVER;
		} else if (phase == Phase.HISSING && ticks >= HISSES_FOR) {
			phase = Phase.SNAPPING;
			ticks = 0;
		} else if (phase == Phase.SNAPPING && ticks >= SNAPS_FOR) {
			phase = Phase.OVER;
		}
		return phase;
	}

	public void bitten() {
		phase = Phase.OVER;
	}
}
