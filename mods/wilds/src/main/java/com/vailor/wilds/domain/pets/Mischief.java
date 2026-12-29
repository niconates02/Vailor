package com.vailor.wilds.domain.pets;

/** What a ferret helps itself to, and for how long. It only ever borrows. */
public final class Mischief {
	/** It brings the thing back by itself after this, if nobody plays with it. */
	static final int KEEPS_FOR = 2400;
	static final int REST = 9000;
	static final int REST_VARIES = 6000;

	/**
	 * @param shiny   one of the small things a ferret likes
	 * @param special named, enchanted or otherwise one of a kind
	 */
	public record Thing(boolean shiny, boolean special) {
	}

	private Mischief() {
	}

	public static boolean wants(Thing thing) {
		return thing.shiny() && !thing.special();
	}

	public static boolean isBored(long takenAt, long now) {
		return now - takenAt >= KEEPS_FOR;
	}

	/** @param roll from 0 up to 1 */
	public static long nextTime(long now, float roll) {
		return now + REST + (long) (roll * REST_VARIES);
	}
}
