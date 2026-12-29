package com.vailor.wilds.domain.ocean;

/**
 * How an animal lets an intruder know before it does anything about it.
 *
 * @param within   blocks at which it minds. Someone sneaking may come half as near again
 * @param patience ticks it threatens before it strikes
 * @param charge   ticks it then goes after an intruder who still has not left
 */
public record Warning(double within, int patience, int charge) {
	public enum Step {
		THREATEN, STRIKE, LET_BE
	}

	public Warning {
		if (within <= 0 || patience <= 0 || charge <= 0) {
			throw new IllegalArgumentException("a warning gives a chance to leave");
		}
	}

	public boolean minds(double distance, boolean sneaking) {
		return distance < (sneaking ? within / 2 : within);
	}

	/** @param ticks since it began to threaten */
	public Step after(int ticks, double distance) {
		if (distance > within * 1.4 || ticks >= patience + charge) {
			return Step.LET_BE;
		}
		return ticks < patience ? Step.THREATEN : Step.STRIKE;
	}
}
