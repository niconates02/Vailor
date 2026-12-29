package com.vailor.machina.domain.item;

/**
 * What a machine slot is for, and so which sides automation may use. Hoppers follow these rules
 * now, and anything else that moves items asks the same questions.
 */
public enum SlotRole {
	INPUT,
	FUEL,
	OUTPUT;

	public enum Side {
		TOP,
		FLANK,
		BOTTOM
	}

	public boolean acceptsFrom(Side side) {
		return this != OUTPUT && side != Side.BOTTOM;
	}

	/** @param spent the item can no longer serve this slot, such as the bucket left by lava */
	public boolean releasesTo(Side side, boolean spent) {
		return switch (this) {
			case INPUT -> false;
			case FUEL -> spent && side == Side.BOTTOM;
			case OUTPUT -> side != Side.TOP;
		};
	}

	/** Whether a side touches this slot at all. */
	public boolean reachableFrom(Side side) {
		return acceptsFrom(side) || releasesTo(side, true);
	}
}
