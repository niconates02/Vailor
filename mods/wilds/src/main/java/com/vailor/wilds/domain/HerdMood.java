package com.vailor.wilds.domain;

/** What the herd as a whole is doing about its alertness. */
public enum HerdMood {
	GRAZING,
	WATCHING,
	FLEEING,
	DEFENDING;

	/** A herd hums only while it grazes. */
	public boolean isSilent() {
		return this != GRAZING;
	}

	public boolean isReacting() {
		return this == FLEEING || this == DEFENDING;
	}
}
