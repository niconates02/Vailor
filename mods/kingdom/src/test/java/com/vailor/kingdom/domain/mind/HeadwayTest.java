package com.vailor.kingdom.domain.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HeadwayTest {
	private static final int LONG = 5000;

	/** Walks ways of so many steps, one after the other, with a look around between them. @return the tick they gave up, or LONG */
	private static int walk(Headway headway, boolean leadsThere, double ends, double beeline, int steps) {
		int tick = 0;
		while (tick < LONG) {
			headway.hasFound(leadsThere, ends, steps + ends, 15);
			for (int step = 1; step <= steps; step++) {
				for (int i = 0; i < 5; i++, tick++) {
					if (!headway.goesOn(true, steps - step + ends)) {
						return tick;
					}
				}
			}
			for (int i = 0; i < 15; i++, tick++) {
				if (!headway.goesOn(false, beeline)) {
					return tick;
				}
			}
		}
		return tick;
	}

	@Test
	void nobodyWalksUpAndDownAlongAWallForGood() {
		assertTrue(walk(new Headway(), false, 3, 3, 8) < 900);
	}

	@Test
	void nobodyStandsAtAWallForGood() {
		// As the crow flies it is nearer than along the ground.
		assertTrue(walk(new Headway(), false, 6, 3, 1) < 900);
	}

	@Test
	void aWayThatNeverWorksIsGivenUp() {
		assertTrue(walk(new Headway(), true, 0, 3, 8) < 1500);
	}

	@Test
	void beingHeldUpAFewTimesIsNoReasonToGiveUp() {
		var headway = new Headway();
		for (int held = 0; held < 4; held++) {
			headway.hasFound(false, 2, 8, 15);
			for (int i = 0; i < 100; i++) {
				assertTrue(headway.goesOn(i < 20, 8 - i / 5), "gave up after being held up " + held + " times");
			}
		}
	}

	@Test
	void aLongWayIsWalkedToTheEnd() {
		var headway = new Headway();
		// In stretches, as far ahead as they can see, each ending nearer than the last.
		for (int ends = 200; ends >= 0; ends -= 20) {
			headway.hasFound(ends == 0, ends, 40 + ends, 15);
			for (int left = 40; left > 0; left--) {
				for (int i = 0; i < 6; i++) {
					assertTrue(headway.goesOn(true, left + ends), "gave up " + ends + " blocks away");
				}
			}
		}
	}

	@Test
	void withoutAnyWayTheyGiveUpSooner() {
		var headway = new Headway();
		int tick = 0;
		while (headway.goesOn(false, 5)) {
			if (++tick % 15 == 0) {
				headway.hasFoundNothing(30);
			}
		}
		assertEquals(74, tick, 15);
	}
}
