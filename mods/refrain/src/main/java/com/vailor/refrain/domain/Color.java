package com.vailor.refrain.domain;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** The colors an allay can have beside the blue one of the game, which has none of these. Saved by name: a name never changes. */
public enum Color {
	GREEN, RED, ORANGE, PINK, YELLOW;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Optional<Color> of(String id) {
		return Arrays.stream(values()).filter(color -> color.id().equals(id)).findAny();
	}
}
