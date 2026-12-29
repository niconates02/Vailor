package com.vailor.harvest.domain;

import java.util.HashMap;
import java.util.Map;

/**
 * Remembers only the soil that differs from natural, for one region of the world. Immutable.
 * Keys are whatever the caller uses to name a patch within the region.
 */
public record SoilLedger(Map<Integer, Soil> patches) {
	public static final SoilLedger EMPTY = new SoilLedger(Map.of());

	public SoilLedger {
		patches = Map.copyOf(patches);
	}

	public Soil at(int patch, long now) {
		Soil soil = patches.get(patch);
		return soil == null ? Soil.natural(now) : soil;
	}

	/** Records the patch and forgets every patch that has returned to natural. */
	public SoilLedger with(int patch, Soil soil, long now) {
		if (!patches.containsKey(patch) && soil.isUnremarkable(now)) {
			return this;
		}
		Map<Integer, Soil> next = new HashMap<>(patches);
		next.put(patch, soil);
		next.values().removeIf(s -> s.isUnremarkable(now));
		return new SoilLedger(next);
	}

	public boolean isEmpty() {
		return patches.isEmpty();
	}
}
