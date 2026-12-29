package com.vailor.wilds.domain.jungle;

/**
 * A tiger closing in on someone. It creeps while unseen, freezes when faced, backs off when stared
 * down, and pounces only on a turned back. After a strike it always withdraws before trying again.
 */
public final class Stalk {
	public enum Phase {
		CREEPING,
		FROZEN,
		BACKING_OFF,
		POUNCING,
		/** It has lost heart. */
		OVER
	}

	/** Ticks of being faced before it backs away. */
	static final int NERVE = 40;
	static final int BACKS_OFF_FOR = 100;
	/** Longest a pounce may take before it misses. */
	static final int POUNCE = 30;
	/** Closer than this to an unaware back, it pounces. */
	static final double POUNCES_WITHIN = 5;
	/** Ticks of creeping in earshot before the first pounce, so its growl always comes well before. */
	static final int WARNING = 40;
	static final int STARED_DOWN_LIMIT = 2;

	private Phase phase = Phase.CREEPING;
	private int ticks;
	private int warned;
	private int staredDown;

	/** One tick passes. {@code near} is close enough to hear it. */
	public Phase tick(double distance, boolean faced, boolean near) {
		ticks++;
		warned += near ? 1 : 0;
		switch (phase) {
			case CREEPING -> {
				if (faced) {
					become(Phase.FROZEN);
				} else if (distance <= POUNCES_WITHIN && warned >= WARNING) {
					become(Phase.POUNCING);
				}
			}
			case FROZEN -> {
				if (!faced) {
					become(Phase.CREEPING);
				} else if (ticks >= NERVE) {
					staredDown++;
					become(staredDown >= STARED_DOWN_LIMIT ? Phase.OVER : Phase.BACKING_OFF);
				}
			}
			case BACKING_OFF -> {
				if (ticks >= BACKS_OFF_FOR) {
					become(Phase.CREEPING);
				}
			}
			case POUNCING -> {
				if (ticks >= POUNCE) {
					become(Phase.BACKING_OFF);
				}
			}
			case OVER -> {
			}
		}
		return phase;
	}

	/** The pounce landed. */
	public void struck() {
		become(Phase.BACKING_OFF);
	}

	private void become(Phase next) {
		phase = next;
		ticks = 0;
	}

	public Phase phase() {
		return phase;
	}
}
