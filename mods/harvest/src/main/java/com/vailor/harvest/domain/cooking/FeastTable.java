package com.vailor.harvest.domain.cooking;

/** A feast on the table and how many helpings are gone. */
public record FeastTable(int taken) {
	public static final int SERVINGS = 6;

	public FeastTable {
		if (taken < 0 || taken >= SERVINGS) {
			throw new IllegalArgumentException("a table with nothing left is not a feast: " + taken);
		}
	}

	public boolean isUntouched() {
		return taken == 0;
	}

	public boolean isLastServing() {
		return taken == SERVINGS - 1;
	}

	public FeastTable serve() {
		return new FeastTable(taken + 1);
	}

	public int left() {
		return SERVINGS - taken;
	}
}
