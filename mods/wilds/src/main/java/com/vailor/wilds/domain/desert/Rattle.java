package com.vailor.wilds.domain.desert;

/**
 * A rattlesnake and whoever came too near. It rattles, and strikes only at somebody who still comes
 * nearer. Backing off ends it, and so does standing still, however close.
 */
public final class Rattle {
	public enum Phase {
		RATTLING,
		STRIKING,
		OVER
	}

	/** Blocks. */
	public static final double MINDS_WITHIN = 5;
	static final double STRIKES_WITHIN = 2.3;
	/** Two seconds in which nothing at all can happen. */
	static final int WARNS_FOR = 40;
	/** After a blow it warns no more than this. */
	static final int WARNS_WHEN_STRUCK = 10;
	/** Ticks of quiet before it believes that nobody means harm. */
	static final int BELIEVES_AFTER = 160;
	/** Blocks in one tick that count as coming nearer. Slower than sneaking. */
	static final double STEP = 0.03;

	private Phase phase = Phase.RATTLING;
	private double before = Double.NaN;
	private int ticks;
	private int quiet;
	private boolean struck;

	public Phase phase() {
		return phase;
	}

	/** Somebody hit it. Standing still no longer helps, being out of reach does. */
	public void struck() {
		if (!struck) {
			struck = true;
			ticks = 0;
		}
	}

	/** One tick passes. */
	public Phase tick(double distance) {
		boolean nearer = before - distance > STEP;
		before = distance;
		ticks++;
		quiet = nearer || struck ? 0 : quiet + 1;
		if (phase == Phase.OVER || distance > MINDS_WITHIN || quiet >= BELIEVES_AFTER) {
			phase = Phase.OVER;
		} else {
			boolean warned = ticks > (struck ? WARNS_WHEN_STRUCK : WARNS_FOR);
			phase = warned && (nearer || struck) && distance <= STRIKES_WITHIN ? Phase.STRIKING : Phase.RATTLING;
		}
		return phase;
	}

	public void bitten() {
		phase = Phase.OVER;
	}
}
