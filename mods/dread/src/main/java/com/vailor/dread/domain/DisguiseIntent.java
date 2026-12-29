package com.vailor.dread.domain;

/** What the creature behind the disguise wants its body to do right now. The game layer decides how. */
public enum DisguiseIntent {
	/** Behave like the animal. */
	ACT_NATURAL,
	/** Stand and face the player. */
	STARE,
	/** Wander over to the player at an animal's pace. */
	DRIFT,
	/** Walk off ground it cannot bear, still passing for an animal. */
	LEAVE,
	/** Drop the shape. */
	SHED,
	ATTACK,
	/** Run for somewhere out of sight. */
	FLEE,
	/** Wait there. */
	HIDE,
	/** Nobody can see: put on another shape now. */
	CHANGE_SHAPE
}
