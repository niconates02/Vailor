package com.vailor.kingdom.domain.person;

import java.util.Locale;

/** What the ruler last asked of someone. The names are saved, so they never change. */
public enum Orders {
	/** Live as they please. */
	NONE,
	FOLLOW,
	WAIT;

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}
}
