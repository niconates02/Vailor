package com.vailor.wilds.dryland.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class RainBloomTest {
	@Test
	void waterOpensItAndKeepsItFresh() {
		assertEquals(RainBloom.FRESH, RainBloom.next(RainBloom.SHUT, true, below -> 1));
		assertEquals(RainBloom.FRESH, RainBloom.next(1, true, below -> 0));
	}

	@Test
	void withoutWaterAShutOneStaysShut() {
		assertEquals(RainBloom.SHUT, RainBloom.next(RainBloom.SHUT, false, below -> 0));
	}

	@Test
	void itShutsAfterSomeDays() {
		Random random = new Random(4);
		double days = 0;
		for (int flower = 0; flower < 2000; flower++) {
			int looks = 0;
			for (int bloom = RainBloom.FRESH; bloom > RainBloom.SHUT; looks++) {
				bloom = RainBloom.next(bloom, false, random::nextInt);
			}
			// A block is looked at once in 4096 / 3 ticks on average.
			days += looks * 4096 / 3.0 / 24_000 / 2000;
		}
		assertTrue(days > 2.5 && days < 3.5, "open for " + days + " days");
	}
}
