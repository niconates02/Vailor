package com.vailor.encore.domain.golem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class StatueLifeTest {
	private static final StatueTimes TIMES = new StatueTimes(10, 10, 6, 6, 3, 2, 5);

	private final StatueLife life = new StatueLife(TIMES, new Random(1));

	private StatueLife.Event pass(int ticks, boolean company, boolean atHome) {
		StatueLife.Event last = StatueLife.Event.NONE;
		for (int i = 0; i < ticks; i++) {
			last = life.tick(company, atHome);
		}
		return last;
	}

	@Test
	void itSleepsForeverWhenNobodyIsThere() {
		pass(10_000, false, true);
		assertEquals(StatueStage.STILL, life.stage());
		assertEquals(10, life.ticksLeft());
	}

	@Test
	void itWakesWalksAndComesHome() {
		pass(11, true, true);
		assertEquals(StatueStage.WAKING, life.stage());
		pass(4, true, true);
		assertEquals(StatueStage.OUT, life.stage());
		pass(7, true, false);
		assertEquals(StatueStage.RETURNING, life.stage());
		pass(1, true, true);
		assertEquals(StatueStage.SETTLING, life.stage());
		pass(3, true, true);
		assertEquals(StatueStage.STILL, life.stage());
	}

	@Test
	void onceAwakeItGoesHomeEvenIfEverybodyLeaves() {
		life.wake();
		pass(4 + 7 + 1 + 3, false, true);
		assertEquals(StatueStage.STILL, life.stage());
	}

	@Test
	void itSaysSoWhenItCannotGetHome() {
		life.resume(StatueStage.RETURNING, 5);
		assertEquals(StatueLife.Event.NONE, pass(5, true, false));
		assertEquals(StatueLife.Event.LOST, pass(1, true, false));
		assertEquals(StatueStage.SETTLING, life.stage());
	}

	@Test
	void aTapWakesOnlyAStatue() {
		life.wake();
		assertEquals(StatueStage.WAKING, life.stage());
		life.resume(StatueStage.OUT, 4);
		life.wake();
		assertEquals(StatueStage.OUT, life.stage());
		assertEquals(4, life.ticksLeft());
		assertTrue(life.isAwake());
	}

	@Test
	void aSaveCannotMakeAStageLastForever() {
		life.resume(StatueStage.STILL, Integer.MAX_VALUE);
		assertEquals(10, life.ticksLeft());
		life.resume(StatueStage.OUT, -4);
		assertEquals(0, life.ticksLeft());
	}

	@Test
	void unknownStagesAreStatues() {
		assertEquals(StatueStage.STILL, StatueStage.byName("DANCING"));
		assertEquals(StatueStage.RETURNING, StatueStage.byName("RETURNING"));
		assertFalse(new StatueLife(TIMES, new Random(2)).isAwake());
	}

	@Test
	void timesMustMakeSense() {
		assertThrows(IllegalArgumentException.class, () -> new StatueTimes(10, 9, 6, 6, 3, 2, 5));
		assertThrows(IllegalArgumentException.class, () -> new StatueTimes(10, 10, 6, 6, 0, 2, 5));
	}
}
