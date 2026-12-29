package com.vailor.harvest.domain.cooking;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CookingTest {
	private static Cooking heat(Cooking cooking, int ticks) {
		for (int i = 0; i < ticks; i++) {
			cooking = cooking.tick(true);
		}
		return cooking;
	}

	@Test
	void cookingAdvancesOnlyWithHeatAndLosesNothingWithout() {
		Cooking half = heat(Cooking.of(100), 50);
		Cooking cold = half;
		for (int i = 0; i < 1000; i++) {
			cold = cold.tick(false);
		}
		assertEquals(half, cold);
		assertFalse(heat(cold, 49).isDone());
		assertTrue(heat(cold, 50).isDone());
	}

	@Test
	void doneFoodHasAFairGraceBeforeItBurns() {
		Cooking done = heat(Cooking.of(60), 60);
		assertTrue(done.isDone());
		assertEquals(200, done.grace(), "quick food still gives ten seconds");
		assertFalse(heat(done, 199).isBurnt());
		assertTrue(heat(done, 200).isBurnt());
		assertEquals(400, Cooking.of(200).grace());
	}

	@Test
	void nothingIsNeverDoneOrBurnt() {
		assertFalse(heat(Cooking.NONE, 5000).isDone());
		assertFalse(heat(Cooking.NONE, 5000).isBurnt());
		assertTrue(heat(Cooking.of(0), 1).isDone(), "instant food still takes a tick");
	}
}
