package com.vailor.machina.domain.gremlin;

/** When a wild gremlin is in the mood for mischief. All times are those of the world, in ticks. */
public final class Temper {
	public static final int SULKS_FOR = 1200;
	/** At least so long, and at most twice that, between one prank and the next. */
	public static final int RESTS_FOR = 2400;

	private long sulksUntil;
	private long nextPrankAt;

	/** It was hit. */
	public void wrong(long now) {
		sulksUntil = now + SULKS_FOR;
	}

	/** It is given credit, and all is forgotten. */
	public void soothe() {
		sulksUntil = 0;
	}

	/** @param dice from 0 to 1 */
	public void pranked(long now, double dice) {
		nextPrankAt = now + RESTS_FOR + (long) (RESTS_FOR * dice);
	}

	public boolean isSulking(long now) {
		return now < sulksUntil;
	}

	public boolean isUpToMischief(long now) {
		return !isSulking(now) && now >= nextPrankAt;
	}

	public long sulksUntil() {
		return sulksUntil;
	}

	public long nextPrankAt() {
		return nextPrankAt;
	}

	public void restore(long sulksUntil, long nextPrankAt) {
		this.sulksUntil = sulksUntil;
		this.nextPrankAt = nextPrankAt;
	}
}
