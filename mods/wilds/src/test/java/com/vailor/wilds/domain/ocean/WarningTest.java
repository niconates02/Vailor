package com.vailor.wilds.domain.ocean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.ocean.Warning.Step;
import org.junit.jupiter.api.Test;

class WarningTest {
	private static final Warning WARNING = new Warning(5, 50, 60);

	@Test
	void sneakingBringsYouCloser() {
		assertTrue(WARNING.minds(4, false));
		assertFalse(WARNING.minds(4, true));
	}

	@Test
	void itThreatensFirstAndThenStrikes() {
		assertEquals(Step.THREATEN, WARNING.after(49, 3));
		assertEquals(Step.STRIKE, WARNING.after(50, 3));
	}

	@Test
	void leavingEndsItAtAnyTime() {
		assertEquals(Step.LET_BE, WARNING.after(10, 8));
		assertEquals(Step.LET_BE, WARNING.after(60, 8));
		assertEquals(Step.LET_BE, WARNING.after(110, 3));
		assertThrows(IllegalArgumentException.class, () -> new Warning(5, 0, 60));
	}
}
