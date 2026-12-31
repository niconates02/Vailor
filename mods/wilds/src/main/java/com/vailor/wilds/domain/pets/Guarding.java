package com.vailor.wilds.domain.pets;

/** What a watchdog does about somebody who should not be there. It is brave, not foolish. */
public final class Guarding {
	public enum Answer {
		IGNORE,
		BARK,
		FIGHT
	}

	/** Blocks from its home at which it speaks up. It fights only within its home itself. */
	public static final double HEARS = 16;
	/** Anything stronger than this is left to people. */
	static final float STRONGEST = 40;
	/** The share of its health below which it only barks. */
	static final float ENOUGH = 0.35F;

	/**
	 * @param toHome    blocks from the middle of its home
	 * @param health    the most it can have
	 * @param dangerous whether biting it would do more harm than good, as with a creeper
	 */
	public record Intruder(double toHome, float health, boolean dangerous) {
	}

	private Guarding() {
	}

	public static Answer answer(Intruder intruder, double homeRange, float ownHealth) {
		if (intruder.toHome() > HEARS) {
			return Answer.IGNORE;
		}
		return intruder.dangerous() || intruder.health() > STRONGEST || intruder.toHome() > homeRange || ownHealth < ENOUGH
				? Answer.BARK : Answer.FIGHT;
	}
}
