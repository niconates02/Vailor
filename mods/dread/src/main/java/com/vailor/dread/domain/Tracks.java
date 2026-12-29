package com.vailor.dread.domain;

import org.jspecify.annotations.Nullable;

/** Decides where something that walks leaves a mark: a few in a row, and then none for a good way, so that nothing is ever covered in them. */
public final class Tracks {
	private final int inARow;
	private final double between;
	private final double untilTheNextRow;
	private @Nullable Spot last;
	private int leftInRow;

	public Tracks(int inARow, double between, double untilTheNextRow) {
		if (!(inARow > 0 && 0 < between && between <= untilTheNextRow)) {
			throw new IllegalArgumentException("rows must be further apart than the marks in them");
		}
		this.inARow = inARow;
		this.between = between;
		this.untilTheNextRow = untilTheNextRow;
	}

	/** Whether a mark is due here. It stays due until one is {@link #left}. */
	public boolean isDueAt(Spot here) {
		return last == null || last.levelDistanceTo(here) >= (leftInRow > 0 ? between : untilTheNextRow);
	}

	public void left(Spot here) {
		leftInRow = leftInRow > 0 ? leftInRow - 1 : inARow - 1;
		last = here;
	}
}
