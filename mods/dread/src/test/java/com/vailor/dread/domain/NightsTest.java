package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NightsTest {
	@Test
	void neverTwiceInANightNorTwoNightsInARow() {
		assertTrue(Nights.isTooSoon(10, 10));
		assertTrue(Nights.isTooSoon(10, 11));
		assertFalse(Nights.isTooSoon(10, 12));
	}

	@Test
	void aClockTurnedBackDoesNotKeepItAway() {
		assertFalse(Nights.isTooSoon(500, 3));
	}
}
