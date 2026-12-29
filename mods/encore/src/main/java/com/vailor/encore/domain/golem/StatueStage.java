package com.vailor.encore.domain.golem;

import java.util.Arrays;

/** Saved by name: never rename one. */
public enum StatueStage {
	STILL,
	WAKING,
	OUT,
	RETURNING,
	/** Back on its spot, turning to face the way it faced. */
	SETTLING;

	public static StatueStage byName(String name) {
		return Arrays.stream(values()).filter(stage -> stage.name().equals(name)).findFirst().orElse(STILL);
	}
}
