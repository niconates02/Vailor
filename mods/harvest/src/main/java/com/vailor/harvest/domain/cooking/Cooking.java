package com.vailor.harvest.domain.cooking;

/** Progress towards being cooked. Without heat it waits: nothing is lost and nothing burns. */
public record Cooking(int ticks, int needed) {
	public static final Cooking NONE = new Cooking(0, 0);
	/** Food left on the heat burns after being done for this many times its cooking time. */
	private static final int BURNS_AFTER = 2;
	private static final int SHORTEST_GRACE = 200;

	public Cooking {
		ticks = Math.max(0, ticks);
		needed = Math.max(0, needed);
	}

	public static Cooking of(int needed) {
		return new Cooking(0, Math.max(1, needed));
	}

	public Cooking tick(boolean heated) {
		return heated && isCooking() ? new Cooking(ticks + 1, needed) : this;
	}

	public boolean isCooking() {
		return needed > 0;
	}

	public boolean isDone() {
		return isCooking() && ticks >= needed;
	}

	/** Only a skillet asks this. Pots and ovens are gentle and never burn anything. */
	public boolean isBurnt() {
		return isCooking() && ticks >= needed + grace();
	}

	/** Ticks between done and burnt. */
	public int grace() {
		return Math.max(SHORTEST_GRACE, needed * BURNS_AFTER);
	}
}
