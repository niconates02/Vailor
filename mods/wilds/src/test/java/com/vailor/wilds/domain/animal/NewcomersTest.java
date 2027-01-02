package com.vailor.wilds.domain.animal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NewcomersTest {
	@Test
	void theyComeUntilThereAreEnough() {
		assertTrue(Newcomers.isRoom(0));
		assertTrue(Newcomers.isRoom(Newcomers.ENOUGH - 1));
		assertFalse(Newcomers.isRoom(Newcomers.ENOUGH));
	}

	@Test
	void theyComeFromBesideAndBehind() {
		assertTrue(Newcomers.isInView(0, 1, 0, 50));
		assertTrue(Newcomers.isInView(0, 1, 40, 50));
		assertFalse(Newcomers.isInView(0, 1, 50, 0));
		assertFalse(Newcomers.isInView(0, 1, 0, -50));
	}
}
