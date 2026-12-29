package com.vailor.wilds.domain.river;

/** What an old catfish makes of things lost in the river: it keeps them, and gives them all back in the end. */
public final class Swallowing {
	/** Ticks. By then whoever dropped it has gone, but the river has not yet taken it. */
	static final int LOST_AFTER = 1800;
	/** Stacks that fit. */
	static final int ROOM = 3;

	private Swallowing() {
	}

	/**
	 * @param lyingFor  ticks since it was dropped
	 * @param swallowed stacks already inside
	 */
	public static boolean takes(int lyingFor, int swallowed) {
		return lyingFor >= LOST_AFTER && swallowed < ROOM;
	}
}
