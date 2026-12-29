package com.vailor.dread.domain;

import java.util.Arrays;

/** Saved by name: never rename one. */
public enum ProcessionStage {
	/** On its road. It has no business with anybody. */
	PASSING,
	/** All of it stands, and every lantern turns to whoever would not let it pass. */
	TURNING,
	/** It has left its road and walks after somebody. */
	FOLLOWING,
	/** Going out, one lantern after the other. */
	FADING;

	public static ProcessionStage byName(String name) {
		return Arrays.stream(values()).filter(stage -> stage.name().equals(name)).findFirst().orElse(PASSING);
	}
}
