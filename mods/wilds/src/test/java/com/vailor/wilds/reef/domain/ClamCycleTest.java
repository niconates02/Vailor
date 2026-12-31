package com.vailor.wilds.reef.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClamCycleTest {
	@Test
	void itStaysShutLongerThanOpen() {
		assertEquals(ClamCycle.SHORTEST_SHUT, ClamCycle.timeUntilItMoves(false, n -> 0));
		assertEquals(ClamCycle.LONGEST_SHUT, ClamCycle.timeUntilItMoves(false, n -> n - 1));
		assertEquals(ClamCycle.SHORTEST_OPEN, ClamCycle.timeUntilItMoves(true, n -> 0));
		assertEquals(ClamCycle.LONGEST_OPEN, ClamCycle.timeUntilItMoves(true, n -> n - 1));
	}

	@Test
	void aPearlNeedsWaterRoomAndLuck() {
		assertTrue(ClamCycle.growsPearl(false, true, n -> 0));
		assertFalse(ClamCycle.growsPearl(false, true, n -> 1));
		assertFalse(ClamCycle.growsPearl(true, true, n -> 0));
		assertFalse(ClamCycle.growsPearl(false, false, n -> 0));
	}

	@Test
	void aPearlTakesDays() {
		double secondsPerChance = 4096 / 3.0 / 20;
		double days = ClamCycle.CHANCES_PER_PEARL * secondsPerChance / 1200;
		assertTrue(days > 3 && days < 5, "days: " + days);
	}

	@Test
	void onlyAnOpenClamGivesItsPearl() {
		assertTrue(ClamCycle.givesPearl(true, true));
		assertFalse(ClamCycle.givesPearl(true, false));
		assertFalse(ClamCycle.givesPearl(false, true));
	}
}
