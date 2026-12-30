package com.vailor.stonewake.domain.clay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LeadingTest {
	/** Flat ground with a wall around a square of so many blocks to each side. */
	private static Pen.Ground wall(int reach, boolean gap) {
		return (x, y, z, nextX, nextZ) -> Math.max(Math.abs(nextX), Math.abs(nextZ)) == reach && !(gap && nextX == reach && nextZ == 0) ? Pen.Ground.BLOCKED : y;
	}

	@Test
	void straysStandBetweenEightAndThirtyTwoBlocksOff() {
		assertFalse(Leads.isStray(8));
		assertTrue(Leads.isStray(8.1));
		assertTrue(Leads.isStray(32));
		assertFalse(Leads.isStray(32.1));
		assertTrue(Leads.isAtHome(8));
		assertFalse(Leads.isAtHome(8.1));
	}

	@Test
	void itTakesNoMoreLeadsThanThereAreAnimalsAndNeverMoreThanFour() {
		assertEquals(2, Leads.missing(0, 0, 2));
		assertEquals(4, Leads.missing(0, 0, 9));
		assertEquals(1, Leads.missing(3, 0, 9));
		assertEquals(1, Leads.missing(0, 3, 9));
		assertEquals(0, Leads.missing(3, 1, 9));
		assertEquals(0, Leads.missing(2, 0, 1));
	}

	@Test
	void aWallWithoutAGapPens() {
		assertTrue(Pen.isPenned(0, 5, 0, wall(6, false)));
		assertFalse(Pen.isPenned(0, 5, 0, wall(6, true)));
		assertFalse(Pen.isPenned(0, 5, 0, wall(200, false)));
	}

	@Test
	void aPenKnowsItsGround() {
		assertNull(Pen.around(0, 5, 0, wall(6, true)));
		Pen pen = Pen.around(0, 5, 0, wall(6, false));
		assertTrue(pen.has(0, 0) && pen.has(5, -5));
		assertFalse(pen.has(6, 0) || pen.has(0, -6) || pen.has(7, 7));
	}
}
