package com.vailor.encore.domain.hunger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.encore.domain.hunger.HungerLife.Beat;
import com.vailor.encore.domain.hunger.HungerLife.Stage;
import org.junit.jupiter.api.Test;

class HungerRulesTest {
	private static int until(HungerLife life, Beat wanted, boolean prey) {
		for (int i = 1; i < 10_000; i++) {
			if (life.tick(prey) == wanted) {
				return i;
			}
		}
		throw new AssertionError("never " + wanted);
	}

	@Test
	void onlyWildAndNobodysIsEdible() {
		assertTrue(new Morsel(true, false, false, false, false).isEdible());
		assertFalse(new Morsel(false, false, false, false, false).isEdible());
		assertFalse(new Morsel(true, true, false, false, false).isEdible());
		assertFalse(new Morsel(true, false, true, false, false).isEdible());
		assertFalse(new Morsel(true, false, false, true, false).isEdible());
		assertFalse(new Morsel(true, false, false, false, true).isEdible());
	}

	@Test
	void itOpensItsEyesThenItsMouthThenItSnaps() {
		HungerLife life = new HungerLife(Stage.LURKS, 0);
		life.tick(true);
		assertEquals(Stage.PEEKS, life.stage());
		assertEquals(HungerLife.TICKS_TO_PEEK, until(life, Beat.GAPE, true));
		assertEquals(HungerLife.TICKS_TO_GAPE, until(life, Beat.SNAP, true));
		assertEquals(HungerLife.TICKS_TO_CHEW, until(life, Beat.SWALLOWED, true));
	}

	@Test
	void whoeverOnlyWalksAcrossItSeesNoMouth() {
		HungerLife life = new HungerLife(Stage.LURKS, 0);
		life.tick(true);
		for (int i = 0; i < HungerLife.TICKS_TO_PEEK; i++) {
			assertEquals(Beat.NOTHING, life.tick(false));
		}
		assertEquals(Stage.LURKS, life.stage());
	}

	@Test
	void itTakesOneMealAtATime() {
		HungerLife life = new HungerLife(Stage.LURKS, 0);
		assertTrue(life.feed());
		assertFalse(life.feed());
		until(life, Beat.SWALLOWED, false);
		assertTrue(life.feed());
	}

	@Test
	void beingHurtDoesNotLoseTheMeal() {
		HungerLife life = new HungerLife(Stage.LURKS, 0);
		life.feed();
		life.flee();
		assertEquals(Stage.CHEWS, life.stage());
		until(life, Beat.SWALLOWED, false);
		life.flee();
		assertEquals(Stage.WALKS, life.stage());
	}

	@Test
	void itMovesNowAndThenAndSettlesAgain() {
		HungerLife life = new HungerLife(Stage.LURKS, 0);
		int walked = 0;
		for (int i = 0; i < 8000; i++) {
			life.tick(false);
			walked += life.stage() == Stage.WALKS ? 1 : 0;
		}
		assertEquals(2 * HungerLife.TICKS_TO_WALK, walked);
	}
}
