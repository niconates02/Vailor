package com.vailor.refrain.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.refrain.domain.Interest.Sight;
import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class InterestTest {
	private static final Sight WORKS = new Sight(true, false, 3, 0), IDLE = new Sight(false, false, 3, 0);
	private final SplittableRandom dice = new SplittableRandom(3);

	/** @return after how many ticks it had enough */
	private int watches(Interest interest, Sight sight, long from) {
		interest.begins(from);
		for (int passed = Interest.MOVES_EVERY; passed < 100_000; passed += Interest.MOVES_EVERY) {
			if (!interest.goesOn(sight, from + passed, dice)) {
				return passed;
			}
		}
		return -1;
	}

	@Test
	void whoWorksComesFirstThenWhoIsNear() {
		assertEquals(-1, Interest.choose(List.of()));
		assertEquals(1, Interest.choose(List.of(new Sight(false, false, 2, 0), new Sight(true, false, 15, 0))));
		assertEquals(2, Interest.choose(List.of(new Sight(true, false, 9, 0), new Sight(false, false, 1, 0), new Sight(true, false, 4, 1))));
	}

	@Test
	void sleepersCrowdsAndTheFarAwayAreLeftAlone() {
		assertEquals(-1, Interest.choose(List.of(new Sight(true, true, 3, 0), new Sight(true, false, 3, Interest.CROWD), new Sight(true, false, Interest.NOTICES + .1, 0))));
		var interest = new Interest();
		interest.begins(0);
		assertFalse(interest.goesOn(new Sight(false, true, 3, 0), 10, dice));
		assertTrue(interest.looksAbout(10), "one who fell asleep is no reason to rest");
		assertFalse(interest.goesOn(new Sight(true, false, Interest.LOSES + 1, 0), 20, dice));
	}

	@Test
	void ofIdlersItSoonHasEnough() {
		assertEquals(Interest.ENOUGH, watches(new Interest(), WORKS, 500), Interest.MOVES_EVERY);
		assertEquals(Interest.ENOUGH / Interest.DULL, watches(new Interest(), IDLE, 500), Interest.MOVES_EVERY);
	}

	@Test
	void thenItRestsAndComesBack() {
		var interest = new Interest();
		assertTrue(interest.looksAbout(0));
		long end = watches(interest, WORKS, 0);
		assertFalse(interest.looksAbout(end + Interest.RESTS - 1));
		assertTrue(interest.looksAbout(end + 2 * Interest.RESTS));
		assertTrue(watches(interest, WORKS, end + 2 * Interest.RESTS) >= Interest.ENOUGH - Interest.MOVES_EVERY, "rested, it is as curious as before");
	}

	@Test
	void whoCannotBeReachedIsTriedAgainSoon() {
		var interest = new Interest();
		interest.triesLater(100);
		assertFalse(interest.looksAbout(120));
		assertTrue(interest.looksAbout(100 + Interest.A_BREATHER));
	}

	@Test
	void aHouseFullOfThemTiresItToo() {
		var interest = new Interest();
		interest.begins(0);
		for (long now = 10; now <= 800; now += 10) {
			assertTrue(interest.goesOn(WORKS, now, dice));
		}
		assertTrue(watches(interest, WORKS, 900) <= Interest.ENOUGH - 800 + Interest.MOVES_EVERY);
	}

	@Test
	void aBreatherBetweenTwoJobsIsStillWork() {
		var interest = new Interest();
		interest.begins(0);
		assertFalse(interest.isAtWork(5));
		interest.goesOn(WORKS, 10, dice);
		interest.goesOn(IDLE, 20, dice);
		assertTrue(interest.isAtWork(10 + Interest.A_BREATHER - 1));
		assertFalse(interest.isAtWork(10 + Interest.A_BREATHER));
		interest.begins(30);
		assertFalse(interest.isAtWork(31), "that was somebody else");
	}

	@Test
	void theHeadRisesSlowlyAndSinksAgain() {
		var up = new Cheer(true, 100);
		var down = new Cheer(false, 100);
		assertEquals(0, up.at(100));
		assertEquals(0, up.at(50));
		assertEquals(.5F, up.at(100 + Cheer.TAKES / 2.0), 1e-6);
		assertEquals(1, up.at(1_000_000));
		assertEquals(1, down.at(100));
		assertEquals(0, down.at(100 + Cheer.TAKES));
	}
}
