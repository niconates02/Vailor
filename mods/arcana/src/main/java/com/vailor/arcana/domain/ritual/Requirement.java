package com.vailor.arcana.domain.ritual;

import java.util.regex.Pattern;

/** Something a ritual asks for: one exact id ({@code minecraft:bread}) or any of a group ({@code #minecraft:candles}). */
public record Requirement(String key) {
	private static final Pattern FORMAT = Pattern.compile("#?[a-z0-9_.-]+:[a-z0-9_./-]+");

	public Requirement {
		if (!FORMAT.matcher(key).matches()) {
			throw new IllegalArgumentException("Not an id or #group: '" + key + "'");
		}
	}

	public boolean isGroup() {
		return key.startsWith("#");
	}

	/** The id without the group marker. */
	public String id() {
		return isGroup() ? key.substring(1) : key;
	}
}
