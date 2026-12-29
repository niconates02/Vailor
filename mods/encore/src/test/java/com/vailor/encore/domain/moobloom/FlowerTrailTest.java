package com.vailor.encore.domain.moobloom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FlowerTrailTest {
	private final FlowerTrail trail = new FlowerTrail();

	@Test
	void itTakesBothTimeAndWalking() {
		trail.pass(FlowerTrail.TICKS_BETWEEN, 0);
		assertFalse(trail.leaveFlower(0));
		trail.pass(0, FlowerTrail.BLOCKS_BETWEEN);
		assertTrue(trail.leaveFlower(0));
	}

	@Test
	void oneFlowerAtATime() {
		trail.pass(FlowerTrail.TICKS_BETWEEN * 5, FlowerTrail.BLOCKS_BETWEEN * 5);
		assertTrue(trail.leaveFlower(0));
		assertFalse(trail.leaveFlower(0));
	}

	@Test
	void aMeadowIsLeftAloneAndNotAskedAgainAtOnce() {
		trail.pass(FlowerTrail.TICKS_BETWEEN, FlowerTrail.BLOCKS_BETWEEN);
		assertFalse(trail.leaveFlower(FlowerTrail.PLENTY));
		assertFalse(trail.isReady());
	}

	@Test
	void nonsenseInASaveIsForgiven() {
		FlowerTrail loaded = FlowerTrail.resume(-5, Double.NaN);
		assertEquals(0, loaded.ticks());
		assertEquals(0, loaded.walked());
	}
}
