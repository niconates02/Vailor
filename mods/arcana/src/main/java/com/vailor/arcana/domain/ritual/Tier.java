package com.vailor.arcana.domain.ritual;

import java.util.Optional;

/** How demanding a ritual is, and the attunement a player needs before trying it. */
public enum Tier {
	FIRST(0),
	SECOND(5),
	THIRD(15);

	private final int requiredAttunement;

	Tier(int requiredAttunement) {
		this.requiredAttunement = requiredAttunement;
	}

	public int level() {
		return ordinal() + 1;
	}

	public int requiredAttunement() {
		return requiredAttunement;
	}

	public Optional<Tier> next() {
		return ordinal() + 1 < values().length ? Optional.of(values()[ordinal() + 1]) : Optional.empty();
	}

	public static Tier ofLevel(int level) {
		if (level < 1 || level > values().length) {
			throw new IllegalArgumentException("Tier must be 1 to " + values().length + ", not " + level);
		}
		return values()[level - 1];
	}
}
