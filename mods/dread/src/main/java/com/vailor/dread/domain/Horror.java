package com.vailor.dread.domain;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Everything the night book can speak of, in the order it does. Saved by id: never rename one. */
public enum Horror {
	TARRIER, SEMBLANT, UNDERMIRE, LATCHWIGHT, SNUFFWICK, CORTEGE;

	/** The same as the id of the creature. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Optional<Horror> byId(String id) {
		return Arrays.stream(values()).filter(horror -> horror.id().equals(id)).findFirst();
	}
}
