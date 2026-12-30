package com.vailor.dread.domain;

public enum ProwlStage {
	/** Goes from tree to tree with its player and watches them. */
	STALKING,
	/** Stands about in somebody else's shape. */
	IMITATING,
	/** Somebody came to it or struck it. */
	HUNTING,
	/** It has had enough for this night. */
	LEAVING;

	/** Reads a saved name. No shape outlasts being saved: whatever is unknown goes back to stalking as well. */
	public static ProwlStage byName(String name) {
		for (ProwlStage stage : values()) {
			if (stage != IMITATING && stage.name().equals(name)) {
				return stage;
			}
		}
		return STALKING;
	}
}
