package com.vailor.machina.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.vailor.machina.domain.forge.Draught;
import org.junit.jupiter.api.Test;

class DraughtTest {
	private static int extraIn(int ticks, double speed) {
		Draught draught = new Draught();
		int extra = 0;
		for (int i = 0; i < ticks; i++) {
			extra += draught.blow(speed);
		}
		return extra;
	}

	@Test
	void theFireGainsAsTheShaftSpeedsUp() {
		assertEquals(0, extraIn(200, 0));
		assertEquals(50, extraIn(200, 8));
		assertEquals(75, extraIn(200, 12));
		assertEquals(200, extraIn(200, 32));
		assertEquals(200, extraIn(200, -32));
	}

	@Test
	void aFireTakesOnlySoMuchAir() {
		assertEquals(400, extraIn(200, 64));
		assertEquals(400, extraIn(200, 256));
	}
}
