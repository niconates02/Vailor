package com.vailor.refrain.domain;

/** What becomes of a wild allay, looked at now and then. */
public enum Stay {
	/** It is somebody's, for good, and is never looked at again. */
	BELONGS,
	/** Somebody is near. */
	SEEN,
	/** Nobody is, but not for long enough. */
	WAITS,
	LEAVES;

	/** @param lastSeen when somebody was near for the last time. The clock of a world can be set back. */
	public static Stay of(boolean isSomebodys, boolean isSomebodyNear, long lastSeen, long now) {
		if (isSomebodys) {
			return BELONGS;
		}
		if (isSomebodyNear) {
			return SEEN;
		}
		return now - lastSeen >= Rarity.WAITS ? LEAVES : WAITS;
	}
}
