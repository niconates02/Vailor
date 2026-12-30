package com.vailor.machina.domain.metal;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** How many grains of each substance are together. Never changes. */
public record Mix(Map<String, Integer> grains) {
	public static final Mix EMPTY = new Mix(Map.of());

	/** What is not there is left out. */
	public Mix {
		TreeMap<String, Integer> sorted = new TreeMap<>();
		grains.forEach((id, amount) -> {
			if (amount < 0) {
				throw new IllegalArgumentException("less than nothing of " + id);
			}
			if (amount > 0) {
				sorted.put(id, amount);
			}
		});
		grains = Collections.unmodifiableMap(sorted);
	}

	public static Mix of(String id, int grains) {
		return new Mix(Map.of(id, grains));
	}

	public int of(String id) {
		return grains.getOrDefault(id, 0);
	}

	public int total() {
		return grains.values().stream().mapToInt(Integer::intValue).sum();
	}

	public boolean isEmpty() {
		return grains.isEmpty();
	}

	public Mix plus(Mix other) {
		Map<String, Integer> sum = new TreeMap<>(grains);
		other.grains.forEach((id, amount) -> sum.merge(id, amount, Integer::sum));
		return new Mix(sum);
	}
}
