package com.vailor.wilds.domain.savanna;

/**
 * How a rhino, which hardly sees, judges what is near it: by how much it moves. Standing still and
 * sneaking go unnoticed. Walking wins its attention, and going on walking brings the charge.
 */
public final class Hearing {
	public enum Reaction {
		IGNORES,
		LISTENS,
		CHARGES
	}

	/** Blocks away beyond which nothing is heard. */
	public static final double RANGE = 12;
	/** Blocks moved per tick that make a sound. Sneaking is about 0.065, walking 0.2. */
	static final double AUDIBLE = 0.1;
	private static final double LEAST = 0.08;
	private static final double CLOSER = 0.27;
	private static final double FADE = 0.12;
	private static final double LISTENS_AT = 0.25;
	private double suspicion;

	/** One observation, a quarter of a second after the last. */
	public Reaction hear(double blocksPerTick, double distance) {
		if (distance < RANGE && isAudible(blocksPerTick)) {
			suspicion = Math.min(1, suspicion + LEAST + CLOSER * (1 - distance / RANGE));
		} else {
			suspicion = Math.max(0, suspicion - FADE);
		}
		return reaction();
	}

	public static boolean isAudible(double blocksPerTick) {
		return blocksPerTick > AUDIBLE;
	}

	/** It charged, or lost interest. */
	public void forget() {
		suspicion = 0;
	}

	public Reaction reaction() {
		return suspicion >= 1 ? Reaction.CHARGES : suspicion >= LISTENS_AT ? Reaction.LISTENS : Reaction.IGNORES;
	}
}
