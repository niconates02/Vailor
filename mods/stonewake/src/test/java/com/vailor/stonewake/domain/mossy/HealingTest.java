package com.vailor.stonewake.domain.mossy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class HealingTest {
	private static void rest(Vigor vigor, int ticks) {
		for (int i = 0; i < ticks; i++) {
			vigor.rest();
		}
	}

	@Test
	void itGivesTenTimesAndThenNeedsAWholePause() {
		Vigor vigor = Vigor.full();
		for (int i = 0; i < Vigor.FULL; i++) {
			assertTrue(vigor.give());
		}
		assertFalse(vigor.give());
		rest(vigor, Vigor.FULL * Vigor.TICKS_TO_REGAIN_ONE - 1);
		assertTrue(vigor.isTired());
		assertFalse(vigor.give());
		vigor.rest();
		assertFalse(vigor.isTired());
		assertTrue(vigor.give());
	}

	@Test
	void whoeverIsNotTiredRegainsAsWellButNeverMoreThanAll() {
		Vigor vigor = Vigor.full();
		vigor.give();
		vigor.give();
		rest(vigor, Vigor.TICKS_TO_REGAIN_ONE);
		assertEquals(Vigor.FULL - 1, vigor.left());
		rest(vigor, 10 * Vigor.TICKS_TO_REGAIN_ONE);
		assertEquals(Vigor.FULL, vigor.left());
	}

	@Test
	void savedNumbersThatMakeNoSenseDoNoHarm() {
		assertEquals(Vigor.FULL, new Vigor(99, false).left());
		assertTrue(new Vigor(-3, false).isTired());
		assertTrue(new Vigor(4, true).isTired());
	}

	@Test
	void theOwnerComesFirstThenTheWorstHurtThenTheNearest() {
		Need owner = new Need(true, 0.9F, 15), dying = new Need(false, 0.1F, 14), near = new Need(false, 0.5F, 2), far = new Need(false, 0.5F, 9);
		assertEquals(List.of(owner, dying, near, far), Stream.of(far, near, dying, owner).sorted(Need.MOST_URGENT_FIRST).toList());
	}
}
