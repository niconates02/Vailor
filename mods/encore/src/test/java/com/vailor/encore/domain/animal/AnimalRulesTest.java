package com.vailor.encore.domain.animal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AnimalRulesTest {
	@Test
	void aMealLastsAndAFailureDoesNotUndoIt() {
		Appetite full = new Appetite(0).fed(100, 1000);
		assertFalse(full.isHungry(1099));
		assertTrue(full.isHungry(1100));
		assertEquals(full, full.gaveUp(200, 50));
		assertFalse(new Appetite(0).gaveUp(200, 50).isHungry(249));
	}

	@Test
	void theDayLastsFromSunriseToDuskOnEveryDay() {
		for (long day = 0; day < 3; day++) {
			assertTrue(Daytime.isAwake(day * 24000 + 6000));
			assertTrue(Daytime.isAwake(day * 24000 + 23500));
			assertFalse(Daytime.isAwake(day * 24000 + 18000));
		}
	}
}
