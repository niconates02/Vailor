package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UneaseTest {
	private static Unease at(double dread, Feeling feeling) {
		return new Unease(new Dread(dread), feeling);
	}

	@Test
	void aCalmPlayerNoticesNothing() {
		Unease calm = at(15, Feeling.FULL);
		assertEquals(0, calm.edges());
		assertEquals(0, calm.heartbeat());
		assertFalse(calm.seesBreath() || calm.hearsThings());
	}

	@Test
	void offIsOffEvenInTheWorstOfIt() {
		Unease worst = at(100, Feeling.OFF);
		assertEquals(0, worst.edges());
		assertEquals(0, worst.heartbeat());
		assertFalse(worst.seesBreath() || worst.hearsThings());
	}

	@Test
	void gentleIsWeakerAndLeavesOutWhatIsNotThere() {
		assertTrue(at(100, Feeling.GENTLE).edges() < at(100, Feeling.FULL).edges());
		assertTrue(at(100, Feeling.GENTLE).heartbeat() < at(100, Feeling.FULL).heartbeat());
		assertTrue(at(100, Feeling.GENTLE).heartbeat() > 0);
		assertFalse(at(100, Feeling.GENTLE).hearsThings());
		assertTrue(at(100, Feeling.FULL).hearsThings());
	}

	@Test
	void frostComesFromTheRimInwardsAndNeverWithoutTheDark() {
		for (int ring = 0; ring < Unease.FROST_RINGS; ring++) {
			assertEquals(0, Unease.frost(at(100, Feeling.OFF).edges(), ring));
			assertEquals(1, Unease.frost(at(100, Feeling.FULL).edges(), ring), 1e-9);
			for (int dread = 1; dread <= 100; dread++) {
				double before = Unease.frost(at(dread - 1, Feeling.FULL).edges(), ring);
				double after = Unease.frost(at(dread, Feeling.FULL).edges(), ring);
				assertTrue(after >= before && after - before < 0.1, "ring " + ring + " at " + dread);
				assertTrue(ring == 0 || after <= Unease.frost(at(dread, Feeling.FULL).edges(), ring - 1), "ring " + ring + " before the one outside it");
			}
		}
		assertEquals(0, Unease.frost(at(40, Feeling.FULL).edges(), 1), "still only at the rim");
		assertTrue(Unease.frost(at(40, Feeling.FULL).edges(), 0) < 0.3, "too plain for so little fear");
	}

	/** No step so large that it would startle, and never so dark that a corner hides something. */
	@Test
	void growsGraduallyAndWithinLimits() {
		for (int dread = 1; dread <= 100; dread++) {
			Unease before = at(dread - 1, Feeling.FULL);
			Unease after = at(dread, Feeling.FULL);
			assertTrue(after.edges() >= before.edges() && after.edges() - before.edges() < 0.02, "edges at " + dread);
			assertTrue(after.heartbeat() >= before.heartbeat() && after.heartbeat() - before.heartbeat() < 0.16, "heart at " + dread);
			assertTrue(after.ticksBetweenBeats() <= before.ticksBetweenBeats() && after.ticksBetweenBeats() >= 15, "pace at " + dread);
		}
		assertEquals(Unease.DARKEST, at(100, Feeling.FULL).edges(), 1e-9);
	}
}
