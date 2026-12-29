package com.vailor.kingdom.domain.realm;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Something the ruler can order for the whole town. Each has a good side and a bad one. The names are saved, so they never change. */
public enum Decree {
	/** Everyone but the watch is indoors early: safe, but evenings are when people meet. */
	CURFEW,
	/** People come although there is little food and there was trouble, and those who live here are not sure about it. */
	OPEN_GATES,
	/** Everyone eats at the hearth at the same hours: friendships grow, and the work waits. */
	SHARED_MEALS,
	/** A tenth of what people make goes to the ruler's hall, and they feel it. */
	TAXES;

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Optional<Decree> of(String key) {
		return Arrays.stream(values()).filter(decree -> decree.key().equals(key)).findFirst();
	}
}
