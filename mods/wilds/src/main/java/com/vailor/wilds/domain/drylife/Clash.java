package com.vailor.wilds.domain.drylife;

/** Two rams at it. Everything follows from the ticks since they began, so both do the same at the same time. */
public record Clash(int rounds) {
	public enum Phase { REARS, CHARGES, HORNS_LOCKED, BACKS_OFF, OVER }

	/** Blocks between the middles of the two: as they rear, and as their horns meet. */
	public static final double APART = 4.6;
	public static final double HEAD_TO_HEAD = 2.6;
	static final int REARS_UNTIL = 18;
	static final int MEETS_AT = 26;
	static final int LOCKED_UNTIL = 36;
	public static final int ROUND = 64;

	public Clash {
		if (rounds < 1) {
			throw new IllegalArgumentException("a clash has at least one round");
		}
	}

	/** After the last knock they leave it at that, without backing off once more. */
	public Phase phaseAt(int tick) {
		int round = tick / ROUND;
		int within = tick % ROUND;
		if (tick < 0 || round >= rounds || round == rounds - 1 && within >= LOCKED_UNTIL) {
			return Phase.OVER;
		}
		return within < REARS_UNTIL ? Phase.REARS : within < MEETS_AT ? Phase.CHARGES : within < LOCKED_UNTIL ? Phase.HORNS_LOCKED : Phase.BACKS_OFF;
	}

	/** Once a round. */
	public boolean knocksAt(int tick) {
		return phaseAt(tick) == Phase.HORNS_LOCKED && tick % ROUND == MEETS_AT;
	}

	/** How far apart they should be then. The charge gathers speed, the way back does not. */
	public double gapAt(int tick) {
		int within = Math.floorMod(tick, ROUND);
		double open = switch (phaseAt(tick)) {
			case REARS -> 1;
			case CHARGES -> 1 - Math.pow((within + 1.0 - REARS_UNTIL) / (MEETS_AT - REARS_UNTIL), 2);
			case HORNS_LOCKED, OVER -> 0;
			case BACKS_OFF -> (within + 1.0 - LOCKED_UNTIL) / (ROUND - LOCKED_UNTIL);
		};
		return HEAD_TO_HEAD + (APART - HEAD_TO_HEAD) * open;
	}
}
