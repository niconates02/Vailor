package com.vailor.dread.domain;

import java.util.Arrays;

/** Saved by name: never rename one. */
public enum VisitStage {
	/** On its way to the door. */
	COMING,
	/** At the door, out of sight. It knocks. */
	WAITING,
	/** Somebody opened to it, or went out to it. */
	LET_IN,
	/** Done here, or driven off. It does no more harm. */
	LEAVING;

	/** Anything unknown goes away again, which harms nobody. */
	public static VisitStage byName(String name) {
		return Arrays.stream(values()).filter(stage -> stage.name().equals(name)).findFirst().orElse(LEAVING);
	}
}
