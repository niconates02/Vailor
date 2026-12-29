package com.vailor.kingdom.domain.speech;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** What is true for someone at the moment they speak, and the names and places they could mention. */
public final class Facts {
	private final Set<String> facts = new HashSet<>();
	private final Map<String, String> words = new HashMap<>();

	public Facts add(String fact) {
		facts.add(fact);
		return this;
	}

	public Facts add(String fact, boolean holds) {
		return holds ? add(fact) : this;
	}

	/** Something a line can mention by name. Saying it is only possible when it is known, so it is a fact too. */
	public Facts word(String slot, String value) {
		if (!value.isBlank()) {
			words.put(slot, value);
		}
		return this;
	}

	public boolean holds(String fact) {
		return facts.contains(fact);
	}

	public Set<String> all() {
		return Set.copyOf(facts);
	}

	public Map<String, String> words() {
		return Map.copyOf(words);
	}
}
