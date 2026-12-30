package com.vailor.stonewake.domain.amethyst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.stonewake.domain.amethyst.Sighting.Belongs;
import com.vailor.stonewake.domain.amethyst.Trail.Step;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class AmethystTest {
	@Test
	void aTrainFollowsTheWayAndDoesNotCutCorners() {
		Trail trail = new Trail();
		for (int x = 0; x <= 10; x++) {
			trail.goOn(new Step(x, 0, 0));
		}
		for (int z = 1; z <= 3; z++) {
			trail.goOn(new Step(10, 0, z));
		}
		assertEquals(new Step(10, 0, 1), trail.place(0));
		assertEquals(new Step(9, 0, 0), trail.place(1));
		assertEquals(new Step(1, 0, 0), trail.place(5));
	}

	@Test
	void standingStillMakesNoWayAndALeapBreaksIt() {
		Trail trail = new Trail();
		for (int i = 0; i < 50; i++) {
			trail.goOn(new Step(0.01 * i, 0, 0));
		}
		assertEquals(new Step(0, 0, 0), trail.place(5));
		trail.goOn(new Step(100, 0, 0));
		assertEquals(new Step(100, 0, 0), trail.place(5));
	}

	@Test
	void wildElvesMatterMostAndThenItsOwners() {
		Sighting wild = new Sighting(Belongs.NOBODY, 40), ours = new Sighting(Belongs.OWNER, 20), theirs = new Sighting(Belongs.SOMEBODY_ELSE, 3), nearer = new Sighting(Belongs.NOBODY, 30);
		assertEquals(List.of(nearer, wild, ours, theirs), Stream.of(theirs, ours, wild, nearer).sorted(Sighting.BEST_FIRST).toList());
		assertTrue(wild.isWorthLeaving(ours));
		assertFalse(nearer.isWorthLeaving(wild));
		assertFalse(theirs.isWorthLeaving(ours));
	}

	@Test
	void itHumsOftenWithAnElfAndSeldomWithout() {
		assertEquals(3, begins(3 * (Humming.HUMS_FOR + Humming.PAUSE_WITH_AN_ELF), true, true));
		assertEquals(1, begins(Humming.PAUSE + Humming.HUMS_FOR, false, true));
		assertEquals(0, begins(5000, true, false));
	}

	private static int begins(int ticks, boolean elf, boolean awake) {
		Humming humming = new Humming();
		int begins = 0;
		for (int i = 0; i < ticks; i++) {
			begins += humming.pass(elf, awake) ? 1 : 0;
		}
		return begins;
	}
}
