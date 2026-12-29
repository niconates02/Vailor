package com.vailor.wilds.domain.animal;

import com.vailor.wilds.domain.Spot;

/** One pursuit, from noticing the target to catching it or giving up. */
public final class Chase {
	/**
	 * @param longest  ticks after which any chase ends
	 * @param farthest blocks from where the chase began
	 * @param outOfElement ticks a water animal keeps going on land, or a land animal in water
	 */
	public record Limits(int longest, double farthest, int outOfElement) {
		public Limits {
			if (longest <= 0 || farthest <= 0 || outOfElement <= 0) {
				throw new IllegalArgumentException("a chase needs limits");
			}
		}
	}

	private final Limits limits;
	private final long startedAt;
	private final Spot start;
	private int outOfElement;

	public Chase(Limits limits, long now, Spot start) {
		this.limits = limits;
		this.startedAt = now;
		this.start = start;
	}

	/** Call once a tick. True once the hunter should give up. */
	public boolean isHopeless(long now, Spot hunter, boolean inItsElement) {
		outOfElement = inItsElement ? 0 : outOfElement + 1;
		return now - startedAt > limits.longest()
				|| outOfElement > limits.outOfElement()
				|| !hunter.within(limits.farthest(), start);
	}
}
