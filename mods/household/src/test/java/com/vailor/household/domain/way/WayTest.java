package com.vailor.household.domain.way;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WayTest {
	/** At a walk of about four blocks a second. */
	private static final double WALKS = 5;

	@Test
	void shortWaysAreWalkedAndThatIsQuicker() {
		assertFalse(AirStep.isBetter(true, 10));
		assertTrue(AirStep.ticks(10) > 10 * WALKS);
		assertTrue(AirStep.isBetter(true, 60));
		assertTrue(AirStep.isBetter(false, 1));
	}

	@Test
	void aLayoutThatIsTwiceAsLongTakesLonger() {
		assertTrue(AirStep.ticks(40) > AirStep.ticks(20) + 40);
	}

	@Test
	void whoeverGetsNoNearerGivesUp() {
		var headway = new Headway();
		assertTrue(headway.goesOn(10));
		for (int i = 0; i < Headway.PATIENCE; i++) {
			assertTrue(headway.goesOn(10 + i % 2));
		}
		assertFalse(headway.goesOn(10));
		assertTrue(headway.goesOn(8));
	}
}
