package com.vailor.encore.domain.barnacle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.encore.domain.barnacle.TongueLash.Beat;
import com.vailor.encore.domain.barnacle.TongueLash.Stage;
import com.vailor.encore.domain.barnacle.TonguePull.Outcome;
import org.junit.jupiter.api.Test;

class BarnacleRulesTest {
	/** What water leaves of your speed each tick: idle, and sprinting through it. */
	private static final double IDLE_DRAG = 0.8;
	private static final double SWIMMING_DRAG = 0.9;
	private static final double SWIMMING_FORCE = 0.0196;

	private static int until(TongueLash lash, Beat wanted) {
		for (int i = 1; i < 1000; i++) {
			if (lash.tick(true) == wanted) {
				return i;
			}
		}
		throw new AssertionError("never " + wanted);
	}

	private static double after(int ticks, double from, double drag, double away) {
		double speed = 0;
		double distance = from;
		for (int i = 0; i < ticks; i++) {
			speed = speed * drag + away;
			distance += speed;
		}
		return distance;
	}

	@Test
	void itGapesLongBeforeItShootsAndAimsWellBefore() {
		TongueLash lash = new TongueLash();
		until(lash, Beat.GAPE);
		int aimed = until(lash, Beat.AIM);
		int shot = until(lash, Beat.SHOOT);
		assertEquals(TongueLash.TICKS_TO_GAPE, aimed + shot);
		assertEquals(TongueLash.AIMS_BEFORE, shot);
	}

	@Test
	void itLetsGoByItselfAndRests() {
		TongueLash lash = new TongueLash();
		until(lash, Beat.SHOOT);
		lash.caught();
		assertEquals(TongueLash.HOLDS_FOR, until(lash, Beat.LET_GO));
		assertTrue(until(lash, Beat.GAPE) >= TongueLash.TICKS_TO_REST);
	}

	@Test
	void aMissComesBack() {
		TongueLash lash = new TongueLash();
		until(lash, Beat.SHOOT);
		for (int i = 0; i < 20; i++) {
			lash.tick(true);
		}
		assertTrue(lash.stage() == Stage.REELS || lash.stage() == Stage.RESTS);
	}

	@Test
	void swimmingHardGetsYouAwayAndDoingNothingDoesNot() {
		assertTrue(after(TongueLash.HOLDS_FOR, 8, SWIMMING_DRAG, SWIMMING_FORCE - TonguePull.STRENGTH) > 10);
		assertTrue(after(TongueLash.HOLDS_FOR, 8, IDLE_DRAG, SWIMMING_FORCE - TonguePull.STRENGTH) > 9);
		assertTrue(after(TongueLash.HOLDS_FOR, 8, IDLE_DRAG, -TonguePull.STRENGTH) < TonguePull.BITES_AT);
	}

	@Test
	void aBlockInTheWayOrTooFarTearsIt() {
		assertEquals(Outcome.PULLS, TonguePull.of(8, true));
		assertEquals(Outcome.TEARS, TonguePull.of(8, false));
		assertEquals(Outcome.TEARS, TonguePull.of(1, false));
		assertEquals(Outcome.TEARS, TonguePull.of(TonguePull.TEARS_AT + 1, true));
		assertEquals(Outcome.BITES, TonguePull.of(1.5, true));
	}
}
