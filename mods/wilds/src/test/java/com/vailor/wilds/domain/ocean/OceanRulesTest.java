package com.vailor.wilds.domain.ocean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OceanRulesTest {
	private static final Rescue RESCUE = new Rescue(0.4, 400, 60, 1200);

	@Test
	void onlyASwimmerShortOfAirIsInTrouble() {
		assertTrue(RESCUE.isInTrouble(true, 100, 300));
		assertFalse(RESCUE.isInTrouble(true, 200, 300));
		assertFalse(RESCUE.isInTrouble(false, 10, 300));
	}

	@Test
	void aRescueEndsWithABreatherOrInTheEndAnyway() {
		assertFalse(RESCUE.isOver(399, 59));
		assertTrue(RESCUE.isOver(100, 60));
		assertTrue(RESCUE.isOver(400, 0));
		assertThrows(IllegalArgumentException.class, () -> new Rescue(0.4, 50, 60, 0));
	}

	@Test
	void itRestsOnlyAfterARescueThatSucceeded() {
		assertEquals(1200, RESCUE.restAfter(60));
		assertTrue(RESCUE.restAfter(59) <= 20);
		assertTrue(RESCUE.restAfter(0) <= 20);
	}

	@Test
	void aWhaleKeepsClearOfTheFloor() {
		SwimDepth deep = new SwimDepth(62, 20, 3);
		assertEquals(53, deep.cruising(6));
		assertEquals(21.5, deep.cruising(500));
		assertEquals(59.4, deep.breathing(), 1e-9);
	}

	@Test
	void shallowWaterIsNoPlaceForAWhale() {
		SwimDepth shallow = new SwimDepth(24, 20, 3);
		assertFalse(shallow.isRoomy());
		assertEquals(20.5, shallow.cruising(6));
		assertTrue(new SwimDepth(26, 20, 3).isRoomy());
	}
}
