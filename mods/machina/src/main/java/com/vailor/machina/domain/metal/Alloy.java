package com.vailor.machina.domain.metal;

import java.util.Map;

/**
 * A mixture with a name.
 *
 * @param parts how many parts of each substance or other alloy, all of the same worth
 */
public record Alloy(String id, int meltsAt, Map<String, Integer> parts, int color) {
	public Alloy {
		parts = Map.copyOf(parts);
		if (parts.isEmpty() || parts.values().stream().anyMatch(part -> part <= 0)) {
			throw new IllegalArgumentException(id + " needs parts");
		}
	}
}
