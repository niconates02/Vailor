package com.vailor.kingdom.domain.person;

import java.util.List;

/**
 * Who someone is. All of it stays the same for life.
 *
 * @param traits ids of two or three traits
 * @param voice how they talk, such as gruff
 * @param likes the kind of food they are fondest of, {@code dislikes} the one they cannot stand
 * @param seed settles everything about them that is too small to have a name
 */
public record Personality(List<String> traits, String voice, String likes, String dislikes, long seed) {
	public Personality {
		traits = List.copyOf(traits);
	}

	public boolean has(String trait) {
		return traits.contains(trait);
	}
}
