package com.vailor.wilds.domain.pets;

/** When a tortoise sleeps the cold away in the ground. Food or warmth wakes it; nothing about it gets worse meanwhile. */
public final class Dugout {
	/** Light of a torch, a campfire or a furnace close by is warmth enough. */
	static final int WARM_LIGHT = 10;
	/** Ticks it stays up after a meal. */
	public static final int AWAKE_AFTER_MEAL = 6000;

	private Dugout() {
	}

	public static boolean isTooCold(boolean freezingLand, int lightOfFires) {
		return freezingLand && lightOfFires < WARM_LIGHT;
	}

	public static boolean sleeps(boolean tooCold, boolean softGround, long fedAt, long now) {
		return tooCold && softGround && (fedAt == 0 || now - fedAt > AWAKE_AFTER_MEAL);
	}
}
