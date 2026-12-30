package com.vailor.dread.domain;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** Everything the night book can speak of, in the order it does. Saved by id: never rename one. */
public enum Horror {
	TARRIER, SEMBLANT, UNDERMIRE, LATCHWIGHT, SNUFFWICK, CORTEGE,
	/** All three kinds. Nobody has written of them, so there are no torn pages. */
	WIGHT;

	private static final Set<String> WIGHTS = Set.of("tall_wight", "crawling_wight", "squatting_wight");

	/** The same as the id of the creature, if there is only one kind. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Optional<Horror> byId(String id) {
		return Arrays.stream(values()).filter(horror -> horror.id().equals(id)).findFirst();
	}

	/** @param creature the id of any kind of creature */
	public static Optional<Horror> ofCreature(String creature) {
		return WIGHTS.contains(creature) ? Optional.of(WIGHT) : byId(creature);
	}

	/** How many torn pages speak of it. */
	public int pages() {
		return this == WIGHT ? 0 : 3;
	}
}
