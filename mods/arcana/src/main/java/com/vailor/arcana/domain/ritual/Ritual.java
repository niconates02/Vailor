package com.vailor.arcana.domain.ritual;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/** One ritual's rules. Offerings may lie on any of its pedestals, one to a pedestal. */
public record Ritual(String id, Tier tier, RitualLayout layout, List<Requirement> offerings) {
	private static final int NOBODY = -1;

	public Ritual {
		offerings = List.copyOf(offerings);
		if (offerings.isEmpty()) {
			throw new IllegalArgumentException(id + " asks for no offerings");
		}
		if (offerings.size() > layout.pedestals().size()) {
			throw new IllegalArgumentException(id + " asks for more offerings than it has pedestals");
		}
	}

	/** Checks every rule at once, so the player hears about everything that is missing. */
	public RitualReading read(RitualSite site, Attunement attunement) {
		List<Offset> standing = new ArrayList<>();
		List<Offset> missingPedestals = new ArrayList<>();
		for (Offset at : layout.pedestals()) {
			(site.isPedestal(at) ? standing : missingPedestals).add(at);
		}
		Map<Offset, Requirement> missingBlocks = new LinkedHashMap<>();
		layout.blocks().forEach((at, wanted) -> {
			if (!site.hasBlock(at, wanted)) {
				missingBlocks.put(at, wanted);
			}
		});

		int[] giver = assignOfferings(site, standing);
		List<Requirement> missingOfferings = new ArrayList<>(offerings);
		LinkedHashSet<Offset> used = new LinkedHashSet<>();
		for (int pedestal = 0; pedestal < giver.length; pedestal++) {
			if (giver[pedestal] != NOBODY) {
				missingOfferings.remove(offerings.get(giver[pedestal]));
				used.add(standing.get(pedestal));
			}
		}
		return new RitualReading(this, attunement.allows(tier), missingPedestals, missingBlocks, missingOfferings, used);
	}

	/**
	 * Gives each pedestal to at most one requirement, meeting as many requirements as possible.
	 * An item can fit both an exact requirement and a group, so earlier choices move when needed.
	 */
	private int[] assignOfferings(RitualSite site, List<Offset> pedestals) {
		int[] giver = new int[pedestals.size()];
		Arrays.fill(giver, NOBODY);
		for (int wanted = 0; wanted < offerings.size(); wanted++) {
			place(wanted, site, pedestals, giver, new boolean[giver.length]);
		}
		return giver;
	}

	private boolean place(int wanted, RitualSite site, List<Offset> pedestals, int[] giver, boolean[] tried) {
		for (int i = 0; i < giver.length; i++) {
			if (!tried[i] && site.hasOffering(pedestals.get(i), offerings.get(wanted))) {
				tried[i] = true;
				if (giver[i] == NOBODY || place(giver[i], site, pedestals, giver, tried)) {
					giver[i] = wanted;
					return true;
				}
			}
		}
		return false;
	}
}
