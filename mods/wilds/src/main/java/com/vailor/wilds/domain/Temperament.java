package com.vailor.wilds.domain;

import java.util.Collection;

/** How bold an animal is, from 0 (bolts at a shadow) to 1 (stands its ground). A herd has the average. */
public record Temperament(double boldness) {
	public static final Temperament STEADY = new Temperament(0.5);
	private static final double BOLD_ENOUGH_TO_DEFEND = 0.45;

	public Temperament {
		boldness = Double.isNaN(boldness) ? 0.5 : Math.clamp(boldness, 0.0, 1.0);
	}

	/** Shared alertness at which heads come up. */
	public double watchesAt() {
		return 0.25 + 0.15 * boldness;
	}

	/** Shared alertness at which the herd stops looking and does something. */
	public double reactsAt() {
		return 0.6 + 0.2 * boldness;
	}

	public boolean defendsYoung() {
		return boldness >= BOLD_ENOUGH_TO_DEFEND;
	}

	/** The next generation: midway between the parents, plus a small individual difference. */
	public Temperament crossedWith(Temperament other, double difference) {
		return new Temperament((boldness + other.boldness) / 2 + difference);
	}

	public static Temperament of(Collection<HerdMember> members) {
		return new Temperament(members.stream().mapToDouble(m -> m.temperament().boldness()).average().orElse(0.5));
	}
}
