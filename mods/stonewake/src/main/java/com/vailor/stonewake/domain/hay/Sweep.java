package com.vailor.stonewake.domain.hay;

/** Looks over a square of ground column by column, a few at a time, so that a search never costs much at once. */
public final class Sweep {
	private final int reach;
	private int next;

	/** @param reach blocks from the middle to each side */
	public Sweep(int reach) {
		this.reach = reach;
	}

	public boolean isDone() {
		return next >= side() * side();
	}

	/** Goes on to the next column. */
	public void advance() {
		next++;
	}

	/** From the middle, where the search is just now. */
	public int x() {
		return next % side() - reach;
	}

	public int z() {
		return next / side() - reach;
	}

	public void restart() {
		next = 0;
	}

	private int side() {
		return 2 * reach + 1;
	}
}
