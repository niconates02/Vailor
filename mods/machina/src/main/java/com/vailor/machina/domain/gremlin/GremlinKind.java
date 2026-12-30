package com.vailor.machina.domain.gremlin;

import java.util.Locale;

/** The families of gremlins, by where they come from. Each has its own colors and comes in several looks. Saved by name. */
public enum GremlinKind {
	/** A biome that is both high and cold belongs to the mountains, as the first family that claims it gets it. */
	MOUNTAIN, MESA, COLD, SWAMP, PALE, NETHER, SOUL;

	/** How many looks each family has. */
	public static final int LOOKS = 4;

	private final String id = name().toLowerCase(Locale.ROOT);

	public String id() {
		return id;
	}

	/** Those of the Nether do not burn. */
	public boolean isOfTheNether() {
		return ordinal() >= NETHER.ordinal();
	}

	public static GremlinKind byId(String id) {
		for (GremlinKind kind : values()) {
			if (kind.id.equals(id)) {
				return kind;
			}
		}
		return SWAMP;
	}

	public static GremlinKind byNumber(int number) {
		return values()[Math.clamp(number, 0, values().length - 1)];
	}
}
