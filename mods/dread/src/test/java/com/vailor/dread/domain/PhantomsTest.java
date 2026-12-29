package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.dread.domain.Phantoms.Phantom;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PhantomsTest {
	@Test
	void areSeldomAndNeverTheSameTwice() {
		Phantoms phantoms = new Phantoms();
		Random random = new Random(7);
		Set<Phantom> heard = EnumSet.noneOf(Phantom.class);
		Phantom last = null;
		int since = 0;
		for (int tick = 0; tick < 72_000 * 4; tick++) {
			since++;
			Optional<Phantom> phantom = phantoms.tick(true, random::nextDouble);
			if (phantom.isPresent()) {
				assertTrue(since >= Phantoms.SHORTEST_WAIT && since <= Phantoms.LONGEST_WAIT, "after " + since);
				assertNotEquals(last, phantom.get());
				last = phantom.get();
				heard.add(last);
				since = 0;
			}
		}
		assertEquals(EnumSet.allOf(Phantom.class), heard);
	}

	@Test
	void neverComeToSomebodyWhoDoesNotHearThings() {
		Phantoms phantoms = new Phantoms();
		for (int tick = 0; tick < 72_000; tick++) {
			assertTrue(phantoms.tick(false, () -> 0).isEmpty());
		}
	}

	@Test
	void goingInAndOutOfFearBringsNoneCloser() {
		Phantoms phantoms = new Phantoms();
		int frightened = 0;
		for (int tick = 0; ; tick++) {
			boolean hears = tick % 3 == 0;
			frightened += hears ? 1 : 0;
			if (phantoms.tick(hears, () -> 0).isPresent()) {
				break;
			}
		}
		assertEquals(Phantoms.SHORTEST_WAIT, frightened);
	}
}
