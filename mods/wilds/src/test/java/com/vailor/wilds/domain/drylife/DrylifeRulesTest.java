package com.vailor.wilds.domain.drylife;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.drylife.Clash.Phase;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DrylifeRulesTest {
	@Test
	void answersComeOneAfterTheOther() {
		Chorus chorus = new Chorus(6000, 35, 40, 15);
		Random random = new Random(1);
		for (int round = 0; round < 200; round++) {
			int last = 0;
			for (int place = 0; place < 5; place++) {
				int at = chorus.answersAfter(place, random::nextInt);
				assertTrue(at > last, "voice " + place + " comes too early");
				last = at;
			}
		}
		assertEquals(6100, chorus.quietUntil(100));
	}

	@Test
	void aChorusThatWouldOverlapIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> new Chorus(6000, 35, 10, 10));
		assertThrows(IllegalArgumentException.class, () -> new Chorus(30, 35, 40, 10));
	}

	@Test
	void aDogWatchesFromAfarAndLeavesWhenNear() {
		assertEquals(Wariness.AT_EASE, Wariness.of(18, false));
		assertEquals(Wariness.WATCHES, Wariness.of(17.9, false));
		assertEquals(Wariness.WATCHES, Wariness.of(9, false));
		assertEquals(Wariness.LEAVES, Wariness.of(8.9, false));
		assertEquals(Wariness.WATCHES, Wariness.of(3, true));
		assertEquals(Wariness.LEAVES, Wariness.of(2.9, true));
	}

	@Test
	void itBitesOnceForABlowAndOnlyWithoutAWayOut() {
		assertFalse(Wariness.bitesBack(5, false, false, false));
		assertTrue(Wariness.bitesBack(5, false, true, false));
		assertTrue(Wariness.bitesBack(5, false, false, true));
		assertFalse(Wariness.bitesBack(5, true, true, true));
		assertFalse(Wariness.bitesBack(100, false, true, true));
		assertFalse(Wariness.bitesBack(-1, false, true, true));
	}

	@Test
	void aPairWaitsThreeDaysForTheOther() {
		PairBond bond = new PairBond(UUID.randomUUID(), 1000);
		assertFalse(bond.isGivenUp(73_000));
		assertTrue(bond.isGivenUp(73_001));
		assertFalse(bond.seen(5000).isGivenUp(73_001));
	}

	@Test
	void ramsRearChargeMeetAndBackOff() {
		Clash clash = new Clash(2);
		assertEquals(Phase.REARS, clash.phaseAt(0));
		assertEquals(Phase.CHARGES, clash.phaseAt(18));
		assertEquals(Phase.HORNS_LOCKED, clash.phaseAt(26));
		assertEquals(Phase.BACKS_OFF, clash.phaseAt(36));
		assertEquals(Phase.REARS, clash.phaseAt(64));
		assertEquals(Phase.OVER, clash.phaseAt(100));
		assertEquals(Phase.OVER, clash.phaseAt(-1));
		int knocks = 0;
		for (int tick = 0; tick < 300; tick++) {
			knocks += clash.knocksAt(tick) ? 1 : 0;
		}
		assertEquals(2, knocks);
	}

	@Test
	void ramsNeverJumpThroughTheAir() {
		Clash clash = new Clash(3);
		assertEquals(Clash.HEAD_TO_HEAD, clash.gapAt(26), 1e-9);
		for (int tick = 1; tick < 3 * 64; tick++) {
			double step = Math.abs(clash.gapAt(tick) - clash.gapAt(tick - 1)) / 2;
			assertTrue(step < 0.27, "each moves " + step + " in tick " + tick);
		}
	}

	/** Lets it fly by the rules of the game and looks where it comes down. */
	@Test
	void aLeapLandsWhereItAims() {
		for (double rise : new double[] {-2, 0, 1, 2}) {
			for (double far : new double[] {1.5, 2, 3, 4, 5}) {
				Leap leap = Leap.over(far, rise);
				double x = 0;
				double y = 0;
				double vx = leap.ahead();
				double vy = leap.up();
				double top = 0;
				for (int tick = 0; tick < leap.ticks(); tick++) {
					x += vx;
					y += vy;
					vx *= tick == 0 ? 0.546 : 0.91;
					vy = (vy - 0.08) * 0.98;
					top = Math.max(top, y);
				}
				assertEquals(far, x, 0.01);
				assertTrue(y <= rise && y > rise - 0.9, "comes down at " + y + " for " + rise);
				assertTrue(top >= rise + 0.6, "scrapes the edge");
				assertTrue(leap.ahead() < 1.2, "shoots off with " + leap.ahead());
			}
		}
		assertThrows(IllegalArgumentException.class, () -> Leap.over(3, 2.5));
		assertThrows(IllegalArgumentException.class, () -> Leap.over(6, 1));
		assertThrows(IllegalArgumentException.class, () -> Leap.over(0, 1));
	}

	@Test
	void flightGoesUphillButNeverTowardsTheDanger() {
		assertTrue(Upland.worth(3, 8, 12) > Upland.worth(0, 8, 18));
		assertTrue(Upland.worth(0, 8, 18) > Upland.worth(-4, 8, 20));
		assertEquals(Double.NEGATIVE_INFINITY, Upland.worth(10, 8, 7));
	}

	@Test
	void aHerdHasOneOrTwoRams() {
		for (int size = 3; size <= 6; size++) {
			int rams = 0;
			for (int place = 0; place < size; place++) {
				rams += Upland.isRam(place) ? 1 : 0;
			}
			assertEquals(size > 3 ? 2 : 1, rams);
		}
	}

	@Test
	void whatSomebodyStandsByIsNotLeft() {
		Leftovers rule = new Leftovers(600, 8);
		assertTrue(rule.isLeft(600, 8));
		assertFalse(rule.isLeft(599, 50));
		assertFalse(rule.isLeft(5000, 7.9));
		assertTrue(rule.isLeft(600, Double.MAX_VALUE));
	}
}
