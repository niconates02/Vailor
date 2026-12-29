package com.vailor.wilds.plants.domain;

/** When a tumbleweed lets go of the ground, and how its journey ends. */
public final class TumbleweedRoll {
	/** At most this many roll near each other, so a windy desert never fills with entities. */
	public static final int MOST_ROLLING_NEARBY = 3;
	public static final int LONGEST_ROLL_TICKS = 400;
	public static final int STUCK_TICKS = 20;

	public enum Next {
		ROLL, SETTLE, FALL_APART
	}

	private TumbleweedRoll() {
	}

	/** Shelter, rain or something in the way downwind holds it in place. */
	public static boolean lifts(boolean openSky, boolean raining, boolean clearDownwind, int alreadyRolling) {
		return openSky && !raining && clearDownwind && alreadyRolling < MOST_ROLLING_NEARBY;
	}

	/** @param stuckTicks how long it has been held up by an obstacle, in ticks */
	public static Next after(int ticks, int stuckTicks, boolean inWater) {
		if (inWater) {
			return Next.FALL_APART;
		}
		return ticks >= LONGEST_ROLL_TICKS || stuckTicks >= STUCK_TICKS ? Next.SETTLE : Next.ROLL;
	}
}
