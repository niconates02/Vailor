package com.vailor.encore.domain.barnacle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ProwlTest {
	private static final int SEA = 63;

	@Test
	void itFollowsDownButNeverUpToTheSurface() {
		assertEquals(20, Prowl.height(30, 20, SEA));
		assertEquals(40, Prowl.height(30, 40, SEA));
		assertEquals(SEA - Prowl.DEEP, Prowl.height(30, 62, SEA));
		assertTrue(SEA - Prowl.height(30, 62, SEA) > TongueLash.REACH, "Who swims at the top is within reach");
	}

	@Test
	void itStopsWithinReachOfItsTongue() {
		assertTrue(Prowl.follows(12));
		assertFalse(Prowl.follows(6));
		assertTrue(Prowl.CLOSE_ENOUGH < TongueLash.REACH);
	}
}
