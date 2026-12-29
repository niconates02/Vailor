package com.vailor.kingdom.domain.mind;

import java.util.Locale;

/** Everything a person can be doing. The names are saved, so they never change. */
public enum Activity {
	SLEEP,
	EAT,
	WORK,
	TALK,
	/** Strolling about, looking at things. Always possible, so nobody is ever without something to do. */
	WANDER,
	/** Keeping indoors at home. */
	SHELTER,
	FLEE,
	FIGHT,
	/** Tending someone who is down. */
	HELP,
	FOLLOW,
	WAIT,
	/** Walking back to the realm from outside it. */
	RETURN,
	/** Standing by the hearthstone, thinking of someone who died. */
	MOURN,
	/** Answering the bell. */
	MUSTER,
	/** Eating, dancing and telling stories at the hearth. */
	FEAST;

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Things that cannot wait for the current business to finish. */
	public boolean isUrgent() {
		return this == FLEE || this == FIGHT || this == HELP || this == MUSTER;
	}
}
