package com.vailor.wilds.domain.coast;

/** A sea otter that was fed may leave a shell, but no more than one a day. Times are in game time, so it survives saving. */
public record ShellGift(long readyAt) {
	private static final int DAY = 24000;
	private static final float CHANCE = 0.34F;
	public static final ShellGift READY = new ShellGift(0);

	/** @param roll a random number from 0 to 1 */
	public boolean isLeft(long now, float roll) {
		return now >= readyAt && roll < CHANCE;
	}

	public static ShellGift after(long now) {
		return new ShellGift(now + DAY);
	}
}
