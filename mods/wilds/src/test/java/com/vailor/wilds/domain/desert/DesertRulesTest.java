package com.vailor.wilds.domain.desert;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.desert.Rattle.Phase;
import org.junit.jupiter.api.Test;

class DesertRulesTest {
	@Test
	void aScorpionWarnsBeforeItStings() {
		Sting sting = new Sting();
		int ticks = 1;
		boolean warned = false;
		while (!sting.tick(true, true)) {
			warned |= sting.warns();
			ticks++;
		}
		assertTrue(warned);
		assertEquals(10, ticks);
	}

	@Test
	void aScorpionLeftAloneCalmsDown() {
		Sting sting = new Sting();
		for (int i = 0; i < 200; i++) {
			assertFalse(sting.tick(i % 30 == 0, i % 30 < 15), "stung someone who kept going away");
		}
		for (int i = 0; i < 20; i++) {
			sting.tick(false, false);
		}
		assertTrue(sting.isAtEase());
	}

	@Test
	void aRattlesnakeNeverStrikesSomeoneWhoStandsStill() {
		Rattle rattle = new Rattle();
		int ticks = 0;
		while (rattle.phase() != Phase.OVER) {
			assertEquals(ticks < Rattle.BELIEVES_AFTER - 1 ? Phase.RATTLING : Phase.OVER, rattle.tick(1));
			ticks++;
		}
		assertEquals(Rattle.BELIEVES_AFTER, ticks);
	}

	@Test
	void aRattlesnakeStrikesWhoeverKeepsComing() {
		Rattle rattle = new Rattle();
		double distance = 5;
		int ticks = 0;
		while (rattle.tick(distance) == Phase.RATTLING) {
			distance = Math.max(0.5, distance - 0.05);
			ticks++;
		}
		assertEquals(Phase.STRIKING, rattle.phase());
		assertTrue(ticks >= Rattle.WARNS_FOR);
	}

	@Test
	void aRattlesnakeWarnsForTwoSecondsHoweverFastYouCome() {
		Rattle rattle = new Rattle();
		for (int i = 0; i < Rattle.WARNS_FOR; i++) {
			assertEquals(Phase.RATTLING, rattle.tick(2 - i * 0.04));
		}
	}

	@Test
	void backingOffEndsIt() {
		Rattle rattle = new Rattle();
		for (double distance = 1; distance <= Rattle.MINDS_WITHIN; distance += 0.05) {
			assertEquals(Phase.RATTLING, rattle.tick(distance));
		}
		assertEquals(Phase.OVER, rattle.tick(Rattle.MINDS_WITHIN + 0.1));
	}

	@Test
	void aStruckSnakeStrikesBackEvenAtSomeoneStandingStill() {
		Rattle rattle = new Rattle();
		rattle.tick(1.5);
		rattle.struck();
		int ticks = 0;
		while (rattle.tick(1.5) != Phase.STRIKING) {
			assertNotEquals(Phase.OVER, rattle.phase());
			ticks++;
		}
		assertEquals(Rattle.WARNS_WHEN_STRUCK, ticks);
	}

	@Test
	void aTailGrowsBackBitByBit() {
		assertTrue(LostTail.canBeShed(-1));
		assertEquals(0, LostTail.length(0));
		assertFalse(LostTail.canBeShed(LostTail.GROWS_FOR - 1));
		assertEquals(LostTail.WHOLE - 1, LostTail.length(LostTail.GROWS_FOR - 1));
		assertTrue(LostTail.canBeShed(LostTail.GROWS_FOR));
	}

	@Test
	void smallLifeHasRoomOfItsOwn() {
		assertTrue(SmallLife.hasRoomFor(SmallLife.MOST - 1, 1, 2));
		assertFalse(SmallLife.hasRoomFor(SmallLife.MOST, 0, 2));
		assertFalse(SmallLife.hasRoomFor(2, 2, 2));
	}
}
