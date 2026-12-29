package com.vailor.arcana.domain.ritual;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.SequencedSet;

/** What must stand around the altar: pedestals for the offerings, and any other blocks. */
public record RitualLayout(SequencedSet<Offset> pedestals, Map<Offset, Requirement> blocks) {
	public RitualLayout {
		pedestals = Collections.unmodifiableSequencedSet(new LinkedHashSet<>(pedestals));
		blocks = Collections.unmodifiableMap(new LinkedHashMap<>(blocks));
		if (pedestals.contains(Offset.ALTAR) || blocks.containsKey(Offset.ALTAR)) {
			throw new IllegalArgumentException("The altar's own place cannot be part of the layout");
		}
		if (!Collections.disjoint(pedestals, blocks.keySet())) {
			throw new IllegalArgumentException("A pedestal and another block share a place");
		}
	}
}
