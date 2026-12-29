package com.vailor.wilds.domain.jungle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.jungle.Theft.Held;
import com.vailor.wilds.domain.jungle.Theft.Holder;
import org.junit.jupiter.api.Test;

class JungleRulesTest {
	// ---- Theft ----

	@Test
	void takesOnlyPlainFood() {
		assertTrue(Theft.canTake(new Held(true, false, false, false, false, false)));
		assertFalse(Theft.canTake(new Held(false, false, false, false, false, false)));
		assertFalse(Theft.canTake(new Held(true, true, false, false, false, false)), "a tool");
		assertFalse(Theft.canTake(new Held(true, false, true, false, false, false)), "armour");
		assertFalse(Theft.canTake(new Held(true, false, false, true, false, false)), "named");
		assertFalse(Theft.canTake(new Held(true, false, false, false, true, false)), "golden");
		assertFalse(Theft.canTake(new Held(true, false, false, false, false, true)), "fruit is asked for");
	}

	@Test
	void daresOnlyWithTheCareless() {
		assertTrue(Theft.dares(new Holder(5, false, false, false)));
		assertFalse(Theft.dares(new Holder(5, true, false, false)));
		assertFalse(Theft.dares(new Holder(5, false, true, false)));
		assertFalse(Theft.dares(new Holder(5, false, false, true)));
		assertFalse(Theft.dares(new Holder(Theft.NOTICES_WITHIN + 1, false, false, false)));
	}

	// ---- Tiger ----

	@Test
	void neverPouncesOnSomeoneFacingIt() {
		Stalk stalk = new Stalk();
		for (int i = 0; i < 1000; i++) {
			assertNotEquals(Stalk.Phase.POUNCING, stalk.tick(2, true, true));
		}
		assertEquals(Stalk.Phase.OVER, stalk.phase());
	}

	@Test
	void growlsLongBeforeItPounces() {
		Stalk stalk = new Stalk();
		int ticks = 1;
		while (stalk.tick(3, false, true) != Stalk.Phase.POUNCING) {
			ticks++;
		}
		assertEquals(Stalk.WARNING, ticks);
	}

	@Test
	void aSneakUpFromAfarCountsNoWarning() {
		Stalk stalk = new Stalk();
		for (int i = 0; i < 500; i++) {
			assertEquals(Stalk.Phase.CREEPING, stalk.tick(3, false, false));
		}
	}

	@Test
	void withdrawsAfterAStrike() {
		Stalk stalk = new Stalk();
		while (stalk.tick(3, false, true) != Stalk.Phase.POUNCING) {
		}
		stalk.struck();
		for (int i = 1; i < Stalk.BACKS_OFF_FOR; i++) {
			assertEquals(Stalk.Phase.BACKING_OFF, stalk.tick(3, false, true));
		}
	}

	@Test
	void aMissedPounceEnds() {
		Stalk stalk = new Stalk();
		while (stalk.tick(3, false, true) != Stalk.Phase.POUNCING) {
		}
		for (int i = 0; i < Stalk.POUNCE; i++) {
			stalk.tick(10, false, true);
		}
		assertEquals(Stalk.Phase.BACKING_OFF, stalk.phase());
	}

	// ---- Gorilla ----

	private static Bluff charged(boolean provoked) {
		Bluff bluff = new Bluff(provoked);
		while (bluff.tick(4, false) != Bluff.Phase.CHARGING) {
		}
		return bluff;
	}

	@Test
	void beatsItsChestBeforeAnythingElse() {
		for (boolean provoked : new boolean[] {false, true}) {
			Bluff bluff = new Bluff(provoked);
			for (int i = 1; i < Bluff.BEATS_FOR; i++) {
				assertEquals(Bluff.Phase.CHEST_BEATING, bluff.tick(1, false));
			}
			assertEquals(Bluff.Phase.CHARGING, bluff.tick(1, false));
		}
	}

	@Test
	void stopsShortAndGivesALastChance() {
		Bluff bluff = charged(false);
		assertEquals(Bluff.Phase.LAST_CHANCE, bluff.tick(2, false));
		for (int i = 1; i < Bluff.WAITS_FOR; i++) {
			assertEquals(Bluff.Phase.LAST_CHANCE, bluff.tick(2, false));
		}
		assertEquals(Bluff.Phase.STRIKING, bluff.tick(2, false));
	}

	@Test
	void backingAwayOrCrouchingEndsIt() {
		Bluff backed = charged(false);
		backed.tick(2, false);
		assertEquals(Bluff.Phase.OVER, backed.tick(Bluff.BACKED_AWAY + 1, false));
		Bluff crouched = charged(false);
		crouched.tick(2, false);
		assertEquals(Bluff.Phase.OVER, crouched.tick(2, true));
	}

	@Test
	void whoHurtsTheFamilyGetsNoLastChance() {
		Bluff bluff = charged(true);
		assertEquals(Bluff.Phase.STRIKING, bluff.tick(2, true));
	}

	@Test
	void oneBlowIsEnough() {
		Bluff bluff = charged(true);
		bluff.tick(2, false);
		bluff.struck();
		assertEquals(Bluff.Phase.OVER, bluff.tick(2, false));
	}
}
