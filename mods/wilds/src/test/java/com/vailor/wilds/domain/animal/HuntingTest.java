package com.vailor.wilds.domain.animal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.animal.ChargePattern.Phase;
import org.junit.jupiter.api.Test;

class HuntingTest {
	private static final Diet DIET = Diet.hunter(24000, 2400, 2);
	private static final Chase.Limits LIMITS = new Chase.Limits(200, 20, 40);
	private static final Spot START = new Spot(0, 0, 0);

	@Test
	void aMealLastsAndAFailureCostsLess() {
		Appetite appetite = new Appetite(0);
		assertTrue(appetite.isHungry(0));
		assertFalse(appetite.fed(100, DIET).isHungry(24099));
		assertTrue(appetite.fed(100, DIET).isHungry(24100));
		assertFalse(appetite.gaveUp(100, DIET).isHungry(2499));
		assertTrue(appetite.gaveUp(100, DIET).isHungry(2500));
	}

	@Test
	void givingUpWhileFullDoesNotMakeItHungrySooner() {
		Appetite full = new Appetite(0).fed(0, DIET);
		assertEquals(full, full.gaveUp(10, DIET));
	}

	@Test
	void keptYoungAndLastAnimalsAreSpared() {
		assertTrue(DIET.mayTake(new Quarry(false, false, 2)));
		assertFalse(DIET.mayTake(new Quarry(true, false, 9)), "named, leashed or tamed");
		assertFalse(DIET.mayTake(new Quarry(false, true, 9)), "young");
		assertFalse(DIET.mayTake(new Quarry(false, false, 1)), "too few left");
		assertFalse(Diet.GRAZER.mayTake(new Quarry(false, false, 9)));
	}

	/** Even a tireless hunter that always succeeds stops at the number it must leave. */
	@Test
	void aHunterCannotEmptyAnArea() {
		int herd = 8;
		Appetite appetite = new Appetite(0);
		for (long now = 0; now < 24000L * 100; now += 100) {
			if (appetite.isHungry(now) && DIET.mayTake(new Quarry(false, false, herd - 1))) {
				herd--;
				appetite = appetite.fed(now, DIET);
			}
		}
		assertEquals(2, herd);
	}

	@Test
	void aChaseEndsByTimeOrDistance() {
		assertFalse(new Chase(LIMITS, 1000, START).isHopeless(1200, START, true));
		assertTrue(new Chase(LIMITS, 1000, START).isHopeless(1201, START, true));
		assertTrue(new Chase(LIMITS, 1000, START).isHopeless(1001, new Spot(21, 0, 0), true));
	}

	@Test
	void aLungeOutOfTheWaterIsShortButReturningToItRestsTheHunter() {
		Chase chase = new Chase(LIMITS, 0, START);
		for (int i = 0; i < 40; i++) {
			assertFalse(chase.isHopeless(i, START, false));
		}
		assertFalse(chase.isHopeless(41, START, true));
		for (int i = 0; i < 40; i++) {
			assertFalse(chase.isHopeless(42 + i, START, false));
		}
		assertTrue(chase.isHopeless(82, START, false));
	}

	@Test
	void sharksCircleThenChargeThenVeerOff() {
		ChargePattern pattern = new ChargePattern(new ChargePattern.Rules(100, 40, 30), true);
		for (int i = 0; i < 100; i++) {
			assertEquals(Phase.CIRCLING, pattern.tick());
		}
		assertEquals(Phase.CHARGING, pattern.tick());
		pattern.breakOff();
		for (int i = 0; i < 30; i++) {
			assertEquals(Phase.VEERING_OFF, pattern.tick());
		}
		assertEquals(Phase.CIRCLING, pattern.tick());
		assertEquals(Phase.CHARGING, new ChargePattern(new ChargePattern.Rules(100, 40, 30), false).phase());
	}

	@Test
	void bloodCarriesFartherTheWorseTheWound() {
		BloodScent scent = new BloodScent(16, 40);
		assertEquals(0, scent.reach(0));
		assertEquals(0, scent.reach(0.04), "a scratch");
		assertEquals(0, scent.reach(Double.NaN));
		assertEquals(28, scent.reach(0.5), 1e-9);
		assertEquals(40, scent.reach(3), 1e-9);
		assertTrue(scent.strength(0.9, 10) > scent.strength(0.3, 10));
		assertTrue(scent.strength(0.5, 5) > scent.strength(0.5, 20));
		assertEquals(0, scent.strength(0.5, 29));
	}
}
