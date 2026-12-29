package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.dread.domain.Procession.Toll;
import org.junit.jupiter.api.Test;

class ProcessionTest {
	private static final ProcessionProfile PROFILE = new ProcessionProfile(100, 3, 1.5, 3, 2);
	private static final Passage QUIET = new Passage(false, false, false, false);
	private static final Passage AFTER_ONE = new Passage(false, false, true, false);

	private final Procession procession = new Procession(PROFILE);

	private void untilItFollows() {
		assertTrue(procession.offended());
		procession.advance(AFTER_ONE, 3);
		assertEquals(ProcessionStage.FOLLOWING, procession.stage());
	}

	@Test
	void leftAloneItWalksItsRoadToTheEndAndLeavesThanks() {
		procession.advance(QUIET, 99);
		assertEquals(ProcessionStage.PASSING, procession.stage());
		procession.advance(QUIET, 1);
		assertEquals(ProcessionStage.FADING, procession.stage());
		assertTrue(procession.leavesThanks());
	}

	@Test
	void whereTheRoadEndsItEnds() {
		assertEquals(ProcessionStage.FADING, procession.advance(new Passage(true, false, false, false), 0.1));
	}

	@Test
	void anOffenceTurnsItFirstAndOnlyThenDoesItFollow() {
		assertTrue(procession.offended());
		procession.advance(AFTER_ONE, 2.9);
		assertEquals(ProcessionStage.TURNING, procession.stage());
		assertEquals(Toll.NONE, procession.reached());
		procession.advance(AFTER_ONE, 0.2);
		assertEquals(ProcessionStage.FOLLOWING, procession.stage());
	}

	@Test
	void keepsToTheFirstWhoOffendedIt() {
		assertTrue(procession.offended());
		assertFalse(procession.offended());
	}

	@Test
	void steppingAsideInTimeIsEnough() {
		assertFalse(procession.blocked(true, 1.4));
		assertFalse(procession.blocked(false, 0.1));
		assertFalse(procession.blocked(true, 1.4));
		assertTrue(procession.blocked(true, 0.2));
	}

	@Test
	void takesWarmthTwiceBeforeItHurtsAndWaitsBetween() {
		untilItFollows();
		assertEquals(Toll.WARMTH, procession.reached());
		assertEquals(Toll.NONE, procession.reached());
		procession.advance(AFTER_ONE, 3);
		assertEquals(Toll.WARMTH, procession.reached());
		procession.advance(AFTER_ONE, 3);
		assertEquals(Toll.HARM, procession.reached());
	}

	@Test
	void followsWithoutTiringUntilDayWaterProtectionOrNobody() {
		untilItFollows();
		procession.advance(AFTER_ONE, 10_000);
		assertEquals(ProcessionStage.FOLLOWING, procession.stage());
		for (Passage end : new Passage[] {new Passage(false, true, true, false), new Passage(false, false, true, true), QUIET}) {
			Procession other = Procession.resume(PROFILE, ProcessionStage.FOLLOWING, 0, 0, true);
			assertEquals(ProcessionStage.FADING, other.advance(end, 0.1));
			assertFalse(other.leavesThanks());
		}
	}

	@Test
	void isAChillFromTheSideAndMoreFromTheFront() {
		assertFalse(procession.presence(5, 20, true, false).seen());
		assertTrue(procession.presence(5, 20, true, false).nearness() > 0);
		untilItFollows();
		assertTrue(procession.presence(5, 20, true, true).seen());
		assertFalse(procession.presence(5, 20, true, false).seen());
	}

	@Test
	void nonsenseThatWasSavedDoesNoHarm() {
		Procession back = Procession.resume(PROFILE, ProcessionStage.TURNING, Double.NaN, -4, false);
		assertEquals(0, back.timeLeft());
		assertEquals(0, back.tolls());
		assertTrue(back.isDisturbed());
		assertEquals(ProcessionStage.PASSING, ProcessionStage.byName("nothing"));
	}
}
