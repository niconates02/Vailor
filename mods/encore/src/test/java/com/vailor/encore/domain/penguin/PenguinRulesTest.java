package com.vailor.encore.domain.penguin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PenguinRulesTest {
	private static final Huddle HUDDLE = new Huddle(0.6, 3);

	@Test
	void aLargerGroupTakesMoreRoom() {
		assertFalse(HUDDLE.isCloseEnough(1.5, 2, false));
		assertTrue(HUDDLE.isCloseEnough(1.5, 9, false));
	}

	@Test
	void oneShoveDoesNotEndIt() {
		double justOut = HUDDLE.radius(6) * 1.1;
		assertFalse(HUDDLE.isCloseEnough(justOut, 6, false));
		assertTrue(HUDDLE.isCloseEnough(justOut, 6, true));
		assertFalse(HUDDLE.isCloseEnough(HUDDLE.radius(6) * 1.5, 6, true));
	}

	@Test
	void twoAreNotAHuddle() {
		assertFalse(HUDDLE.warms(2));
		assertTrue(HUDDLE.warms(3));
		assertThrows(IllegalArgumentException.class, () -> new Huddle(0, 3));
	}

	@Test
	void penguinsHelpABoatALittleAndNoMoreThanThreeOfThem() {
		assertEquals(1, Escort.boost(0));
		assertEquals(1.25, Escort.boost(1), 1e-9);
		assertTrue(Escort.boost(2) > Escort.boost(1) && Escort.boost(3) > Escort.boost(2));
		assertEquals(Escort.boost(3), Escort.boost(20));
		assertTrue(Escort.boost(20) <= 1.4);
	}
}
