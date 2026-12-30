package com.vailor.dread.domain;

public enum ProwlIntent {
	/** Be half behind a tree, as far from the player as {@link Prowl#keeps()} says. */
	LURK,
	/** Not move at all. */
	HOLD,
	/** Get out of sight, behind the nearest tree. */
	HIDE,
	/** Out of sight, and in the mood for it: take on somebody's shape now, or say that there is none. */
	TAKE_SHAPE,
	/** Be seen from far away in the shape it has. */
	SHOW,
	/** Go for the player. */
	CHASE,
	/** Go away from everybody. */
	GO,
	/** Be gone. */
	VANISH
}
