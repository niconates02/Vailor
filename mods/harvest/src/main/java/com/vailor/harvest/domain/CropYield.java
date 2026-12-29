package com.vailor.harvest.domain;

/** What one ripe plant gives. Always at least one seed, so worn soil never strands a farmer. */
public record CropYield(int produce, int seeds) {
	public CropYield {
		if (produce < 1 || seeds < 1) {
			throw new IllegalArgumentException("a ripe plant always gives produce and a seed");
		}
	}
}
