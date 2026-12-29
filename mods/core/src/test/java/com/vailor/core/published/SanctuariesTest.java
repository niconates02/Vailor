package com.vailor.core.published;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SanctuariesTest {
	private static final WorldPosition HOME = new WorldPosition("minecraft:overworld", 0, 64, 0);
	private static final WorldPosition AWAY = new WorldPosition("minecraft:overworld", 500, 64, 0);

	@Test
	void nothingIsProtectedUntilSomeoneSaysSo() {
		assertFalse(new Sanctuaries().protects(HOME));
	}

	@Test
	void anyProviderIsEnough() {
		Sanctuaries sanctuaries = new Sanctuaries();
		sanctuaries.add(place -> false);
		sanctuaries.add(place -> place.distanceSquaredTo(HOME) <= 100);
		assertTrue(sanctuaries.protects(HOME));
		assertFalse(sanctuaries.protects(AWAY));
	}
}
