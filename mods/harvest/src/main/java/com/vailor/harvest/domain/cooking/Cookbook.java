package com.vailor.harvest.domain.cooking;

import java.util.HashSet;
import java.util.Set;

/** The dishes one person knows. Immutable. Dishes no longer in the game are kept, harmlessly. */
public record Cookbook(Set<String> known) {
	public static final Cookbook EMPTY = new Cookbook(Set.of());

	public Cookbook {
		known = Set.copyOf(known);
	}

	public boolean knows(String dish) {
		return known.contains(dish);
	}

	public Cookbook with(String dish) {
		if (knows(dish)) {
			return this;
		}
		Set<String> next = new HashSet<>(known);
		next.add(dish);
		return new Cookbook(next);
	}
}
