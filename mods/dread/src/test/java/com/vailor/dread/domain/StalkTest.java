package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class StalkTest {
	private static final StalkProfile P = StalkProfile.TARRIER;
	private static final double STEP = 0.25;

	private static Observation unseen(double distance, double dread) {
		return new Observation(distance, false, new Dread(dread), false, false);
	}

	private static Observation lookedAt(double distance, double dread) {
		return new Observation(distance, true, new Dread(dread), false, false);
	}

	private static Stalk in(StalkPhase phase) {
		return Stalk.resume(P, phase, 0);
	}

	private static StalkIntent advanceFor(Stalk stalk, Observation seen, double seconds) {
		StalkIntent last = null;
		for (double t = 0; t < seconds; t += STEP) {
			last = stalk.advance(seen, STEP);
		}
		return last;
	}

	@Test
	void comesNearerUntilItCanWatchThenStands() {
		Stalk stalk = new Stalk(P);
		assertEquals(StalkIntent.APPROACH, stalk.advance(unseen(33, 0), STEP));
		assertEquals(StalkIntent.WATCH, stalk.advance(unseen(27, 0), STEP));
		assertEquals(StalkPhase.WATCHING, stalk.phase());
	}

	@Test
	void backsOffWhenAWatchedPlayerWandersTooNear() {
		assertEquals(StalkIntent.WITHDRAW, in(StalkPhase.WATCHING).advance(unseen(8, 0), STEP));
	}

	@ParameterizedTest
	@EnumSource(StalkPhase.class)
	void onlyWatchesAShelteredPlayerHoweverTerrified(StalkPhase start) {
		Stalk stalk = in(start);
		Observation sheltered = new Observation(20, false, new Dread(100), false, true);
		assertEquals(StalkIntent.WATCH, advanceFor(stalk, sheltered, 60));
		assertEquals(StalkPhase.WATCHING, stalk.phase());
		stalk.advance(unseen(10, 100), STEP);
		stalk.advance(unseen(10, 100), STEP);
		assertEquals(StalkPhase.HUNTING, stalk.phase(), "leaving shelter puts them back in danger");
	}

	@ParameterizedTest
	@EnumSource(StalkPhase.class)
	void neverHuntsAPlayerWhoseDreadIsLow(StalkPhase start) {
		for (double distance = 0; distance < 40; distance += 2) {
			Stalk stalk = in(start);
			for (int i = 0; i < 200; i++) {
				assertNotEquals(StalkIntent.ATTACK, stalk.advance(unseen(distance, P.closeAt() - 0.1), STEP));
				assertNotEquals(StalkPhase.HUNTING, stalk.phase());
			}
		}
	}

	@Test
	void highDreadLetsItCloseInAndThenHunt() {
		Stalk stalk = in(StalkPhase.WATCHING);
		assertEquals(StalkIntent.APPROACH, stalk.advance(unseen(20, 60), STEP));
		assertEquals(StalkPhase.CLOSING, stalk.phase());
		assertEquals(StalkIntent.APPROACH, stalk.advance(unseen(20, 90), STEP), "too far off to hunt yet");
		assertEquals(StalkIntent.ATTACK, stalk.advance(unseen(11, 90), STEP));
	}

	@Test
	void standsCloseBehindAPlayerNotYetFrightenedEnough() {
		Stalk stalk = in(StalkPhase.CLOSING);
		assertEquals(StalkIntent.WATCH, advanceFor(stalk, unseen(5, 70), 30));
		assertEquals(StalkPhase.CLOSING, stalk.phase());
	}

	@Test
	void losesInterestOnlyOnceDreadHasClearlyFallen() {
		Stalk stalk = in(StalkPhase.CLOSING);
		stalk.advance(unseen(20, 40), STEP);
		assertEquals(StalkPhase.CLOSING, stalk.phase());
		stalk.advance(unseen(20, 34), STEP);
		assertEquals(StalkPhase.WATCHING, stalk.phase());
	}

	@ParameterizedTest
	@EnumSource(StalkPhase.class)
	void freezesInAnyPhaseWhenLookedAt(StalkPhase start) {
		assertEquals(StalkIntent.FREEZE, in(start).advance(lookedAt(11, 90), STEP));
	}

	@Test
	void aLongStareDrivesItOffAndItStaysAwayForAWhile() {
		Stalk stalk = in(StalkPhase.HUNTING);
		assertEquals(StalkIntent.WITHDRAW, advanceFor(stalk, lookedAt(10, 90), P.nerve()));
		assertEquals(StalkPhase.DISTANT, stalk.phase());
		assertEquals(StalkIntent.WITHDRAW, advanceFor(stalk, unseen(10, 90), P.rest() - 1));
		assertEquals(StalkPhase.DISTANT, stalk.phase());
		advanceFor(stalk, unseen(10, 90), 1);
		assertEquals(StalkPhase.WATCHING, stalk.phase());
	}

	@Test
	void glancesDoNotAddUp() {
		Stalk stalk = in(StalkPhase.CLOSING);
		for (int i = 0; i < 10; i++) {
			assertEquals(StalkIntent.FREEZE, advanceFor(stalk, lookedAt(20, 60), P.nerve() - 1));
			assertEquals(StalkIntent.APPROACH, stalk.advance(unseen(20, 60), STEP));
		}
	}

	@Test
	void standsStillOnceFarEnoughAwayAndStillResting() {
		Stalk stalk = Stalk.resume(P, StalkPhase.DISTANT, P.rest());
		assertEquals(StalkIntent.WATCH, stalk.advance(unseen(P.loseRange() + 1, 0), STEP));
	}

	@Test
	void oneBlowEndsTheHunt() {
		Stalk stalk = in(StalkPhase.HUNTING);
		stalk.struck();
		assertEquals(StalkIntent.WITHDRAW, stalk.advance(unseen(2, 100), STEP));
	}

	@Test
	void woundsDriveItOffUnlessItIsHunting() {
		Stalk watching = in(StalkPhase.WATCHING);
		watching.wounded();
		assertEquals(P.rest(), watching.restLeft());
		Stalk hunting = in(StalkPhase.HUNTING);
		hunting.wounded();
		assertEquals(StalkPhase.HUNTING, hunting.phase());
	}

	@ParameterizedTest
	@EnumSource(StalkPhase.class)
	void daylightAlwaysDrivesItOff(StalkPhase start) {
		Stalk stalk = in(start);
		assertEquals(StalkIntent.WITHDRAW, stalk.advance(new Observation(5, false, new Dread(100), true, false), STEP));
		assertEquals(StalkPhase.DISTANT, stalk.phase());
	}

	@Test
	void aPlayerWhoGetsFarAwayHasEscaped() {
		Stalk stalk = in(StalkPhase.HUNTING);
		stalk.advance(unseen(P.loseRange() + 1, 100), STEP);
		assertEquals(StalkPhase.DISTANT, stalk.phase());
	}

	@Test
	void badSavedValuesStartOverSafely() {
		assertEquals(StalkPhase.DISTANT, StalkPhase.byName("no_such_phase"));
		assertEquals(P.rest(), Stalk.resume(P, StalkPhase.DISTANT, 1e9).restLeft());
		assertEquals(0, Stalk.resume(P, StalkPhase.DISTANT, Double.NaN).restLeft());
	}

	@Test
	void aProfileThatHuntsCalmPlayersIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> new StalkProfile(28, 14, 6, 12, 50, 50, 3, 12));
	}
}
