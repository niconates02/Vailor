package com.vailor.dread.domain;

import java.util.Arrays;

/** Saved by name: never rename one. */
public enum LurkStage {
	/** Part of the swamp. */
	SETTLED,
	/** Something was heard. */
	LISTENING,
	/** On its way to the sound, below the surface. */
	CLOSING,
	/** Rearing up over the spot. The one warning there is. */
	RISING,
	/** Came down. Gathering itself. */
	SPENT,
	/** Driven off, or dried out. */
	RETREATING;

	public static LurkStage byName(String name) {
		return Arrays.stream(values()).filter(stage -> stage.name().equals(name)).findFirst().orElse(SETTLED);
	}
}
