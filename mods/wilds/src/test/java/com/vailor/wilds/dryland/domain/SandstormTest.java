package com.vailor.wilds.dryland.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.dryland.domain.Sandstorm.Phase;
import java.util.Random;
import org.junit.jupiter.api.Test;

class SandstormTest {
	@Test
	void theyAreRareAndLastThreeToSixMinutes() {
		for (int seed = 0; seed < 500; seed++) {
			Sandstorm storm = Sandstorm.next(1000, new Random(seed)::nextInt);
			assertTrue(storm.begins() - 1000 >= 60_000 && storm.begins() - 1000 <= 144_000);
			assertTrue(storm.lasts() >= 3 * 1200 && storm.lasts() <= 6 * 1200);
			assertEquals(Phase.FAR_OFF, storm.phaseAt(1000));
		}
	}

	@Test
	void aLowWindAnnouncesItForTwentySeconds() {
		Sandstorm storm = Sandstorm.called(500, 4000);
		assertEquals(Phase.COMING, storm.phaseAt(500));
		assertEquals(900, storm.begins());
		for (long now = 501; now < 900; now++) {
			assertTrue(storm.strengthAt(now) > 0 && storm.strengthAt(now) <= 0.21F, "at " + now + ": " + storm.strengthAt(now));
		}
		assertEquals(Phase.BLOWING, storm.phaseAt(900));
	}

	@Test
	void itSwellsAndDiesDownWithoutAJump() {
		Sandstorm storm = Sandstorm.called(0, 4000);
		float before = 0;
		for (long now = 0; now <= 4500; now++) {
			float strength = storm.strengthAt(now);
			assertTrue(Math.abs(strength - before) < 0.02F, "jumps at " + now);
			before = strength;
		}
		assertEquals(1, storm.strengthAt(2000));
		assertEquals(0, storm.strengthAt(4400));
		assertEquals(Phase.OVER, storm.phaseAt(4400));
	}

	@Test
	void aStoppedStormDiesDownInFifteenSeconds() {
		Sandstorm storm = Sandstorm.called(0, 4000).settling(1000);
		assertEquals(Phase.BLOWING, storm.phaseAt(1299));
		assertEquals(Phase.OVER, storm.phaseAt(1300));
		assertEquals(1, storm.strengthAt(1000));
	}
}
