package com.vailor.dread.domain;

public enum DisguiseStage {
	/** Passing for an ordinary animal. */
	WORN,
	/** Dropping the shape. It can do nothing else until that is over. */
	SHEDDING,
	/** In its true form, coming for the player. */
	HUNTING,
	/** Still in its true form, getting away to somewhere it can put on another shape. */
	SLIPPING_AWAY;

	/** Reads a saved name; anything unknown is a harmless animal again. */
	public static DisguiseStage byName(String name) {
		for (DisguiseStage stage : values()) {
			if (stage.name().equals(name)) {
				return stage;
			}
		}
		return WORN;
	}
}
