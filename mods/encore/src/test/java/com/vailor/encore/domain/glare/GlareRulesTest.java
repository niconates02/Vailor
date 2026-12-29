package com.vailor.encore.domain.glare;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GlareRulesTest {
	@Test
	void anyBlockLightKeepsMonstersAway() {
		assertTrue(new Gloom(0, 0, true).breedsMonsters());
		assertFalse(new Gloom(1, 0, true).breedsMonsters());
	}

	@Test
	void openSkyIsNoReasonToSulk() {
		assertTrue(new Gloom(0, 7, true).isDark());
		assertFalse(new Gloom(0, 8, true).isDark());
	}

	@Test
	void aDarkCrackTooSmallForMonstersIsFine() {
		assertTrue(new Gloom(0, 0, false).isDark());
		assertFalse(new Gloom(0, 0, false).breedsMonsters());
	}

	@Test
	void everySingleReasonIsEnoughToKeepTheTorch() {
		assertTrue(new TorchLeave(true, true, true, true, true).isGiven());
		assertFalse(new TorchLeave(false, true, true, true, true).isGiven());
		assertFalse(new TorchLeave(true, false, true, true, true).isGiven());
		assertFalse(new TorchLeave(true, true, false, true, true).isGiven());
		assertFalse(new TorchLeave(true, true, true, false, true).isGiven());
		assertFalse(new TorchLeave(true, true, true, true, false).isGiven());
	}
}
