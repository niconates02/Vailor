package com.vailor.kingdom.domain.work;

import java.util.Map;

/**
 * What a town has in store, and what its ruler wants kept back.
 *
 * @param counts how many of each item, by its id
 * @param keeps how many of an item the ruler wants to stay in store. Work never takes the town below it.
 */
public record Stock(Map<String, Integer> counts, Map<String, Integer> keeps) {
	public Stock {
		counts = Map.copyOf(counts);
		keeps = Map.copyOf(keeps);
	}

	public int of(String item) {
		return counts.getOrDefault(item, 0);
	}

	public int kept(String item) {
		return keeps.getOrDefault(item, 0);
	}

	/** How many may be used up or sold. */
	public int spare(String item) {
		return Math.max(0, of(item) - kept(item));
	}

	/** How many more it takes to have what the ruler asked for. */
	public int lacking(String item) {
		return Math.max(0, kept(item) - of(item));
	}
}
