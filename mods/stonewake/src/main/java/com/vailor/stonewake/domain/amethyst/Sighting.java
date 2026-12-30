package com.vailor.stonewake.domain.amethyst;

import java.util.Comparator;

/** An elf that was seen, whether through a wall or not. */
public record Sighting(Belongs belongs, double distance) {
	/** In the order in which they matter. */
	public enum Belongs { NOBODY, OWNER, SOMEBODY_ELSE }

	/** Wild ones first, then those of the golem's owner, and of two alike the nearer. */
	public static final Comparator<Sighting> BEST_FIRST = Comparator.comparing(Sighting::belongs).thenComparing(Sighting::distance);

	/** Once it follows one it stays with it, unless another matters more. */
	public boolean isWorthLeaving(Sighting present) {
		return belongs.compareTo(present.belongs) < 0;
	}
}
