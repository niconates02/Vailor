package com.vailor.wilds.domain.pets;

/** What a pet was told to do. A click by its owner moves on to the next. */
public enum Order {
	FOLLOW,
	SIT,
	/** Goes about its own life around its bed, or around where it was told if it has none. */
	STAY_HOME;

	public Order next() {
		return values()[(ordinal() + 1) % values().length];
	}
}
