package com.vailor.kingdom.domain.building;

import java.util.Locale;

/** One thing a kind of building must have, such as two beds. */
public record Requirement(Subject what, int amount) {
	public enum Subject {
		BED,
		ENTRANCE,
		/** Blocks of floor a person can stand on. */
		FLOOR,
		/** The least light on nearly all of the floor. */
		LIGHT,
		STORAGE,
		WORKSTATION,
		/** Corner stakes of an open-air plot. */
		STAKE,
		SOIL,
		/** Open water. */
		WATER,
		/** Stone nobody has worked yet. */
		STONE,
		/** How far a platform is above the ground around it. */
		HEIGHT,
		/** Ladders or stairs from the ground to the platform. */
		WAY_UP,
		/** Sides, of eight, with nothing in the way of the eye. */
		VIEW,
		/** A chair with something tall behind it. */
		THRONE,
		BANNER;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public Requirement {
		if (amount < 1) {
			throw new IllegalArgumentException("A requirement needs a positive amount, not " + amount);
		}
	}
}
