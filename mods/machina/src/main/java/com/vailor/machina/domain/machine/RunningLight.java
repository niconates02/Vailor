package com.vailor.machina.domain.machine;

/**
 * Whether a machine looks (and later sounds) like it is running. It stays on for a moment after
 * the last active tick, so a machine starved every other tick glows steadily instead of flickering.
 */
public final class RunningLight {
	public static final int LINGER_TICKS = 20;
	private int ticksLeft;

	/** Call once a tick. */
	public boolean update(boolean active) {
		ticksLeft = active ? LINGER_TICKS : Math.max(0, ticksLeft - 1);
		return ticksLeft > 0;
	}
}
