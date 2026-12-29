package com.vailor.kingdom.domain.realm;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What the ruler has found out about each person. The realm book tells no more than this. */
public final class Lore {
	public static final String NAME = "name";
	public static final String LIKES = "likes";
	public static final String DISLIKES = "dislikes";
	/** Followed by the id of a trait. */
	public static final String TRAIT = "trait.";

	/** Followed by who it is. */
	private static final String FRIEND = "friend.";

	private final Map<UUID, Set<String>> known = new HashMap<>();

	public Lore() {
	}

	public Lore(Map<UUID, ? extends Iterable<String>> saved) {
		saved.forEach((who, facts) -> facts.forEach(fact -> learn(who, fact)));
	}

	public static String trait(String id) {
		return TRAIT + id;
	}

	public static String friend(UUID of) {
		return FRIEND + of;
	}

	/** @return whether it was news */
	public boolean learn(UUID who, String fact) {
		return known.computeIfAbsent(who, w -> new LinkedHashSet<>()).add(fact);
	}

	public boolean knows(UUID who, String fact) {
		return known.getOrDefault(who, Set.of()).contains(fact);
	}

	public Map<UUID, Set<String>> all() {
		return Map.copyOf(known);
	}

	void forget(UUID who) {
		known.remove(who);
	}
}
