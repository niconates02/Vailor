package com.vailor.machina.domain.wood;

/**
 * What the sawmill cuts wood into. Each is worked out from what the same wood gives in the crafting
 * grid, so wood from any mod gets its own planks, slabs and stairs. A saw wastes less than an axe:
 * nothing comes out worse than by hand.
 */
public enum Cut {
	/** Logs into planks: half as many again. */
	PLANKS(1, 1, 3, 2, 2),
	/** A plank block is exactly two slabs. */
	SLABS(3, 1, 1, 3, 1),
	/** Stairs are three quarters of a block, so three blocks are exactly four stairs. */
	STAIRS(6, 3, 1, 1, 2),
	/** Half as many again. */
	STICKS(2, 1, 3, 4, 1);

	private final int handTakes;
	private final int takes;
	private final int times;
	private final int over;
	private final int turns;

	Cut(int handTakes, int takes, int times, int over, int turns) {
		this.handTakes = handTakes;
		this.takes = takes;
		this.times = times;
		this.over = over;
		this.turns = turns;
	}

	/** How many the crafting grid takes for one crafting. */
	public int handTakes() {
		return handTakes;
	}

	/** How many the saw takes for one job. */
	public int takes() {
		return takes;
	}

	/** @param handGives how many one crafting of the same thing gives */
	public int gives(int handGives) {
		return handGives * times / over;
	}

	public int turns() {
		return turns;
	}

	public Cut next() {
		return values()[(ordinal() + 1) % values().length];
	}
}
