package com.vailor.dread.domain;

/** What it does next. Carrying it out is the creature's business. */
public enum LurkIntent {
	LIE_STILL,
	/** Awake, but not moving. */
	LISTEN,
	/** Shifts a little towards the sound while nobody is looking. */
	CREEP,
	CLOSE_IN,
	REAR_UP,
	/** Given once per rise: the weight comes down on {@link Lurk#target()} now. */
	SLAM,
	GATHER,
	GO_UNDER
}
