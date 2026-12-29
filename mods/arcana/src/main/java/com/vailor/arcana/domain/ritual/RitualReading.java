package com.vailor.arcana.domain.ritual;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The result of checking one ritual at one altar: ready, or a full list of what is missing. */
public record RitualReading(Ritual ritual, boolean attuned, List<Offset> missingPedestals,
		Map<Offset, Requirement> missingBlocks, List<Requirement> missingOfferings, Set<Offset> usedPedestals) {
	/** Ready first, then the one asking for most, then a fixed order so the choice never flickers. */
	private static final Comparator<RitualReading> BEST_FIRST = Comparator
			.comparing(RitualReading::ready).reversed()
			.thenComparing(RitualReading::missingCount)
			.thenComparing(reading -> -reading.usedPedestals().size())
			.thenComparing(reading -> reading.ritual().id());

	public RitualReading {
		missingPedestals = List.copyOf(missingPedestals);
		missingBlocks = Collections.unmodifiableMap(missingBlocks);
		missingOfferings = List.copyOf(missingOfferings);
		usedPedestals = Collections.unmodifiableSet(new LinkedHashSet<>(usedPedestals));
	}

	public boolean ready() {
		return attuned && missingCount() == 0;
	}

	private int missingCount() {
		return missingPedestals.size() + missingBlocks.size() + missingOfferings.size();
	}

	/** Which ritual the player most likely means: a ready one, or else the closest to ready. */
	public static Optional<RitualReading> best(Collection<Ritual> rituals, RitualSite site, Attunement attunement) {
		return rituals.stream().map(ritual -> ritual.read(site, attunement)).min(BEST_FIRST);
	}
}
