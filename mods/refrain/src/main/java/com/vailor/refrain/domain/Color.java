package com.vailor.refrain.domain;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** The colors an allay can have beside the blue one of the game, which has none of these. Saved by name and sent by place: a name never changes, and a new one goes last. */
public enum Color {
	GREEN, RED, ORANGE, PINK, YELLOW, GRAY;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Optional<Color> of(String id) {
		return Arrays.stream(values()).filter(color -> color.id().equals(id)).findAny();
	}
}
