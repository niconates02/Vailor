package com.vailor.dread.domain;

/** What the visitor does next. Carrying it out is the creature's business. */
public enum VisitIntent {
	COME,
	/** Stands beside the door and listens. */
	STAND,
	/** Somebody can see it where it stands. */
	STEP_ASIDE,
	/** Given once for each knock. */
	KNOCK,
	/** Fills the doorway for a moment: the time there is to shut it again. */
	LOOM,
	/** After whoever let it in. */
	ENTER,
	GO,
	/** Nobody is looking any more, or there is no way out: it is not there. */
	VANISH
}
