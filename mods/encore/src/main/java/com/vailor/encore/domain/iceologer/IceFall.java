package com.vailor.encore.domain.iceologer;

/**
 * One block of conjured ice, from the ground beside its maker to where it breaks. It follows its victim slowly,
 * then stops dead: from {@link Stage#LOCKS} on, the shadow below it is exactly where it will land.
 */
public final class IceFall {
	public enum Stage { RISES, HANGS, LOCKS, FALLS, BROKEN }

	public static final int TICKS_TO_RISE = 30;
	public static final int TICKS_TO_HANG = 25;
	/** The fair warning. */
	public static final int TICKS_LOCKED = 20;
	static final int LONGEST_FALL = 40;
	/** Slower than a walk (0.216 blocks a tick), so nobody who keeps walking is under it when it stops. */
	public static final double FOLLOWS_AT = 0.15;
	private static final double GRAVITY = 0.06;
	private static final double FASTEST = 1.2;

	private Stage stage = Stage.RISES;
	private int ticks;
	private double speed;

	public void tick() {
		ticks++;
		switch (stage) {
			case RISES -> after(TICKS_TO_RISE, Stage.HANGS);
			case HANGS -> after(TICKS_TO_HANG, Stage.LOCKS);
			case LOCKS -> after(TICKS_LOCKED, Stage.FALLS);
			case FALLS -> {
				speed = Math.min(FASTEST, speed + GRAVITY);
				after(LONGEST_FALL, Stage.BROKEN);
			}
			case BROKEN -> { }
		}
	}

	private void after(int limit, Stage next) {
		if (ticks >= limit) {
			stage = next;
			ticks = 0;
		}
	}

	public void shatter() {
		stage = Stage.BROKEN;
	}

	public Stage stage() {
		return stage;
	}

	/** Blocks to sink this tick. */
	public double speed() {
		return stage == Stage.FALLS ? speed : 0;
	}

	/** 0 on the ground, 1 at full height. */
	public double risen() {
		return stage == Stage.RISES ? (double) ticks / TICKS_TO_RISE : 1;
	}

	/** Until it stops, killing its maker undoes it. */
	public boolean needsItsMaker() {
		return stage == Stage.RISES || stage == Stage.HANGS || stage == Stage.LOCKS;
	}
}
