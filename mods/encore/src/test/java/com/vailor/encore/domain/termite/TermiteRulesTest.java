package com.vailor.encore.domain.termite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TermiteRulesTest {
	@Test
	void onlyWildDeadWoodIsFood() {
		assertTrue(new Deadwood(true, true, true).isFood());
		assertFalse(new Deadwood(false, true, true).isFood());
		assertFalse(new Deadwood(true, false, true).isFood());
		assertFalse(new Deadwood(true, true, false).isFood());
	}

	@Test
	void everyFourthChipMakesAMushroom() {
		int chips = 0;
		int mushrooms = 0;
		for (int i = 0; i < 3 * FungusGarden.CHIPS; i++) {
			chips = FungusGarden.add(chips);
			mushrooms += FungusGarden.grew(chips) ? 1 : 0;
		}
		assertEquals(3, mushrooms);
		assertEquals(0, chips);
	}
}
