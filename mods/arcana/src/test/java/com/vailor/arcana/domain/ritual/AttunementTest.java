package com.vailor.arcana.domain.ritual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AttunementTest {
	@Test
	void aNewPlayerCanOnlyPerformTheFirstTier() {
		assertTrue(Attunement.NONE.allows(Tier.FIRST));
		assertFalse(Attunement.NONE.allows(Tier.SECOND));
	}

	@Test
	void aTierOpensExactlyAtItsThreshold() {
		int needed = Tier.SECOND.requiredAttunement();
		assertEquals(Tier.FIRST, new Attunement(needed - 1).tier());
		assertEquals(Tier.SECOND, new Attunement(needed).tier());
	}

	@Test
	void everyTierCanBeReachedByRepeatingTheOneBelow() {
		Attunement attunement = Attunement.NONE;
		for (int i = 0; i < 100; i++) {
			attunement = attunement.afterCompleting(attunement.tier());
		}
		assertEquals(Tier.THIRD, attunement.tier());
		assertTrue(attunement.tier().next().isEmpty());
	}

	@Test
	void neverOverflowsOrGoesNegative() {
		assertEquals(Integer.MAX_VALUE, new Attunement(Integer.MAX_VALUE).afterCompleting(Tier.THIRD).points());
		assertThrows(IllegalArgumentException.class, () -> new Attunement(-1));
		assertThrows(IllegalArgumentException.class, () -> Tier.ofLevel(0));
	}
}
