package com.vailor.kingdom.domain.person;

import java.util.List;
import java.util.Map;

/**
 * A lasting part of someone's character, read from data.
 *
 * @param id saved with people, so it never changes
 * @param clashes traits nobody can have together with this one
 * @param needs how fast a need runs down, 1 being ordinary
 * @param rise hours later than others that they get up; {@code retire} hours later to bed
 * @param nerve added to how much danger they will face
 * @param notice how far off danger bothers them, 1 being ordinary
 * @param pace walking speed, 1 being ordinary
 * @param warmth how fast bonds change, {@code learning} how fast skill grows
 * @param grudge how slowly bad memories fade, 1 being ordinary, and {@code gratitude} the good ones
 */
public record Trait(String id, List<String> clashes, List<Leaning> leanings, Map<Need, Double> needs, double rise, double retire,
		double nerve, double notice, double pace, double warmth, double learning, double grudge, double gratitude) {
	public Trait {
		clashes = List.copyOf(clashes);
		leanings = List.copyOf(leanings);
		needs = Map.copyOf(needs);
	}

	public boolean clashesWith(Trait other) {
		return id.equals(other.id) || clashes.contains(other.id) || other.clashes.contains(id);
	}
}
