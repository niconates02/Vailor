package com.vailor.wilds.domain.jungle;

/**
 * A silverback driving someone off. First it beats its chest, then it charges and stops short. Only
 * someone who still stands there, or who hurts its family, is struck.
 */
public final class Bluff {
	public enum Phase {
		CHEST_BEATING,
		CHARGING,
		/** Stands over them, waiting for them to go. */
		LAST_CHANCE,
		STRIKING,
		OVER
	}

	static final int BEATS_FOR = 60;
	static final int CHARGES_FOR = 60;
	static final int WAITS_FOR = 50;
	static final int STRIKES_FOR = 60;
	/** Stops this far from them. */
	static final double STOPS_SHORT = 2.8;
	/** Further than this is respectful enough. */
	static final double FAR_ENOUGH = 8;
	/** After a charge, this much room is enough. */
	static final double BACKED_AWAY = 5;

	private final boolean provoked;
	private Phase phase = Phase.CHEST_BEATING;
	private int ticks;

	/** @param provoked it or its family was hurt, which earns a chest beat but no last chance */
	public Bluff(boolean provoked) {
		this.provoked = provoked;
	}

	/** One tick passes. {@code humble} is someone crouching low. */
	public Phase tick(double distance, boolean humble) {
		ticks++;
		if (phase == Phase.OVER || distance > FAR_ENOUGH * (provoked ? 2 : 1)
				|| !provoked && humble && phase != Phase.STRIKING) {
			become(Phase.OVER);
			return phase;
		}
		switch (phase) {
			case CHEST_BEATING -> {
				if (ticks >= BEATS_FOR) {
					become(Phase.CHARGING);
				}
			}
			case CHARGING -> {
				if (distance <= STOPS_SHORT) {
					become(provoked ? Phase.STRIKING : Phase.LAST_CHANCE);
				} else if (ticks >= CHARGES_FOR) {
					become(Phase.OVER);
				}
			}
			case LAST_CHANCE -> {
				if (distance > BACKED_AWAY) {
					become(Phase.OVER);
				} else if (ticks >= WAITS_FOR) {
					become(Phase.STRIKING);
				}
			}
			case STRIKING -> {
				if (ticks >= STRIKES_FOR) {
					become(Phase.OVER);
				}
			}
			case OVER -> {
			}
		}
		return phase;
	}

	/** One blow is the whole punishment. */
	public void struck() {
		become(Phase.OVER);
	}

	private void become(Phase next) {
		if (phase != next) {
			phase = next;
			ticks = 0;
		}
	}

	public Phase phase() {
		return phase;
	}
}
