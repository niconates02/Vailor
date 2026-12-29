package com.vailor.arcana.domain.ritual;

import com.vailor.arcana.application.PerformRitual;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A pretend altar. An offering is listed under every requirement it would meet. */
public final class FakeSite implements PerformRitual.Altar {
	private final Set<Offset> pedestals = new HashSet<>();
	private final Map<Offset, Requirement> blocks = new HashMap<>();
	public final Map<Offset, List<Requirement>> offerings = new HashMap<>();

	public FakeSite pedestals(Offset... at) {
		pedestals.addAll(List.of(at));
		return this;
	}

	public FakeSite block(Offset at, Requirement block) {
		blocks.put(at, block);
		return this;
	}

	public FakeSite offer(Offset at, Requirement... meets) {
		offerings.put(at, List.of(meets));
		return this;
	}

	@Override
	public boolean isPedestal(Offset at) {
		return pedestals.contains(at);
	}

	@Override
	public boolean hasBlock(Offset at, Requirement wanted) {
		return wanted.equals(blocks.get(at));
	}

	@Override
	public boolean hasOffering(Offset pedestal, Requirement wanted) {
		return offerings.getOrDefault(pedestal, List.of()).contains(wanted);
	}

	@Override
	public void consumeOfferings(Set<Offset> used) {
		offerings.keySet().removeAll(used);
	}
}
