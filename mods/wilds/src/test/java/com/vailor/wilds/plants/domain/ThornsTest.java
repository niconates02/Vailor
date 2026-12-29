package com.vailor.wilds.plants.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThornsTest {
	private static final double WALKING = 0.216;
	private static final double SNEAKING = 0.065;

	@Test
	void walkingThroughHurts() {
		assertTrue(Thorns.prick(WALKING, false, false));
	}

	@Test
	void sneakingOrStandingStillDoesNot() {
		assertFalse(Thorns.prick(SNEAKING, false, false));
		assertFalse(Thorns.prick(0, false, false));
		assertFalse(Thorns.prick(Thorns.CAREFUL_SPEED, false, false));
	}

	@Test
	void coveredLegsAndAnimalsAreSafe() {
		assertFalse(Thorns.prick(WALKING, true, false));
		assertFalse(Thorns.prick(WALKING, false, true));
	}
}
