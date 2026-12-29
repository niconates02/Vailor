package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class VisitTest {
	private static final VisitProfile P = VisitProfile.LATCHWIGHT;
	private static final double STEP = 0.25;
	/** Nothing the matter, and nobody has opened. */
	private static final Doorstep QUIET = new Doorstep(true, true, true, false, false, false, false, 0, true, false);
	private static final Doorstep ON_THE_WAY = new Doorstep(true, false, true, false, false, false, false, 0, true, false);
	private static final Doorstep OPENED = new Doorstep(true, true, false, true, false, false, false, 0, true, false);
	private static final Doorstep MET = new Doorstep(true, true, true, false, true, true, false, 0, true, false);
	private static final Doorstep SEEN = new Doorstep(true, true, true, false, false, true, false, 0, true, false);
	private static final Doorstep REPELLED = new Doorstep(true, true, true, false, false, true, true, 0, true, false);
	private static final Doorstep UNWELCOME = new Doorstep(false, true, true, false, false, true, false, 0, true, false);

	private static Visit in(VisitStage stage) {
		return Visit.resume(P, stage, Double.NaN, 1, 0);
	}

	private static Doorstep inside(int light, boolean hasPrey, boolean cutOff) {
		return new Doorstep(true, false, false, false, true, true, false, light, hasPrey, cutOff);
	}

	private static VisitIntent advanceFor(Visit visit, Doorstep now, double seconds) {
		VisitIntent last = null;
		for (double t = 0; t < seconds; t += STEP) {
			last = visit.advance(now, STEP);
		}
		return last;
	}

	@Test
	void knocksThreeTimesThreeWithLongPausesThenLeaves() {
		Visit visit = new Visit(P);
		assertEquals(VisitIntent.COME, visit.advance(ON_THE_WAY, STEP));
		List<Double> knocks = new ArrayList<>();
		double time = 0;
		while (visit.stage() != VisitStage.LEAVING) {
			if (visit.advance(QUIET, STEP) == VisitIntent.KNOCK) {
				knocks.add(time);
			}
			time += STEP;
			assertNotEquals(VisitStage.LET_IN, visit.stage(), "came in unasked");
			assertTrue(time < 120, "never left");
		}
		assertEquals(9, knocks.size());
		for (int i = 1; i < knocks.size(); i++) {
			assertEquals(i % 3 == 0 ? P.pause() : P.betweenKnocks(), knocks.get(i) - knocks.get(i - 1), 1e-9, "before knock " + i);
		}
	}

	@Test
	void openingLetsItInAndSoDoesGoingOut() {
		for (Doorstep answer : List.of(OPENED, MET)) {
			Visit visit = in(VisitStage.WAITING);
			assertFalse(visit.canStrike());
			assertEquals(VisitIntent.LOOM, visit.advance(answer, STEP));
			advanceFor(visit, inside(0, true, false), P.looms() - STEP);
			assertFalse(visit.canStrike(), "struck before the door could be shut");
			assertEquals(VisitIntent.ENTER, visit.advance(inside(0, true, false), STEP));
			assertTrue(visit.canStrike());
		}
	}

	@Test
	void nobodyLetsItInWhoHasHeardNoKnock() {
		for (VisitStage early : List.of(VisitStage.COMING, VisitStage.WAITING)) {
			Visit visit = Visit.resume(P, early, Double.NaN, 0, 0);
			visit.advance(MET, STEP);
			assertEquals(VisitStage.LEAVING, visit.stage());
		}
	}

	@Test
	void stepsAsideWhenSeenAndDoesNotKnock() {
		Visit visit = Visit.resume(P, VisitStage.WAITING, 0, 1, 0);
		assertEquals(VisitIntent.STEP_ASIDE, visit.advance(SEEN, STEP));
		assertEquals(1, visit.knocked());
		assertEquals(VisitIntent.KNOCK, visit.advance(QUIET, STEP));
		advanceFor(visit, SEEN, P.shyFor());
		assertEquals(VisitStage.LEAVING, visit.stage(), "bore being looked at for ever");
	}

	@Test
	void doesNotKnockAtAnOpenDoorNorWaitThereForEver() {
		Visit visit = Visit.resume(P, VisitStage.WAITING, 0, 1, 0);
		Doorstep ajar = new Doorstep(true, true, false, false, false, false, false, 0, true, false);
		assertEquals(VisitIntent.STAND, visit.advance(ajar, STEP));
		advanceFor(visit, ajar, P.pause());
		assertEquals(VisitStage.LEAVING, visit.stage());
		assertEquals(1, visit.knocked());
	}

	@Test
	void givesUpWhenThereIsNoWayToTheDoor() {
		Visit visit = new Visit(P);
		advanceFor(visit, ON_THE_WAY, P.comesFor());
		assertEquals(VisitStage.LEAVING, visit.stage());
	}

	@Test
	void aBarredDoorOrASleeperEndsTheVisit() {
		for (VisitStage stage : List.of(VisitStage.COMING, VisitStage.WAITING)) {
			Visit visit = in(stage);
			assertEquals(VisitIntent.GO, visit.advance(UNWELCOME, STEP));
			assertEquals(VisitStage.LEAVING, visit.stage());
		}
	}

	@Test
	void aDoorShutInItsFaceSendsItAway() {
		Visit visit = in(VisitStage.LET_IN);
		advanceFor(visit, inside(0, true, false), P.looms());
		visit.advance(inside(0, true, true), STEP);
		assertEquals(VisitIntent.ENTER, visit.advance(inside(0, true, false), STEP), "one bad moment is not a shut door");
		advanceFor(visit, inside(0, true, true), P.shutOutAfter());
		assertEquals(VisitStage.LEAVING, visit.stage());
	}

	@Test
	void strongLightDrivesItOutAndWeakLightDoesNot() {
		Visit visit = in(VisitStage.LET_IN);
		advanceFor(visit, inside(P.strongLight() - 1, true, false), 20);
		assertEquals(VisitStage.LET_IN, visit.stage());
		advanceFor(visit, inside(P.strongLight(), true, false), P.bearsLight());
		assertEquals(VisitStage.LEAVING, visit.stage());
	}

	@Test
	void blowsDriveItOut() {
		Visit visit = in(VisitStage.LET_IN);
		for (int blow = 1; blow < P.blows(); blow++) {
			visit.wounded();
			assertEquals(VisitStage.LET_IN, visit.stage());
		}
		visit.wounded();
		assertEquals(VisitStage.LEAVING, visit.stage());
		Visit outside = in(VisitStage.WAITING);
		outside.wounded();
		assertEquals(VisitStage.LEAVING, outside.stage());
	}

	@Test
	void leavesWhenItsPreyIsGoneOrItsTimeIsUp() {
		Visit alone = in(VisitStage.LET_IN);
		alone.advance(inside(0, false, false), STEP);
		assertEquals(VisitStage.LEAVING, alone.stage());
		Visit late = in(VisitStage.LET_IN);
		advanceFor(late, inside(0, true, false), P.staysFor());
		assertEquals(VisitStage.LEAVING, late.stage());
	}

	@ParameterizedTest
	@EnumSource(VisitStage.class)
	void dayAndProtectedGroundAlwaysDriveItOff(VisitStage start) {
		Visit visit = in(start);
		assertEquals(VisitIntent.GO, visit.advance(REPELLED, STEP));
		assertFalse(visit.canStrike());
	}

	@Test
	void onceLeavingItIsHarmlessAndSoonGone() {
		Visit visit = in(VisitStage.LEAVING);
		assertEquals(VisitIntent.GO, visit.advance(MET, STEP));
		assertEquals(VisitIntent.GO, visit.advance(SEEN, STEP));
		assertFalse(visit.canStrike());
		assertEquals(VisitIntent.VANISH, visit.advance(QUIET, STEP));
		assertEquals(VisitIntent.VANISH, advanceFor(in(VisitStage.LEAVING), SEEN, P.leavesFor()));
	}

	@Test
	void isFeltBehindTheDoorAndSeenOnlyOnceInside() {
		assertFalse(in(VisitStage.WAITING).presence(4, 24, true).seen());
		assertTrue(in(VisitStage.WAITING).presence(4, 24, true).nearness() > 0.5);
		assertTrue(in(VisitStage.LET_IN).presence(4, 24, true).seen());
		assertEquals(Presence.NONE, in(VisitStage.LEAVING).presence(1, 24, true));
	}

	@Test
	void badSavedValuesAreMadeSafe() {
		assertEquals(VisitStage.LEAVING, VisitStage.byName("no_such_stage"));
		Visit visit = Visit.resume(P, VisitStage.WAITING, 1e9, 99, -5);
		assertEquals(P.pause(), visit.timeLeft());
		assertEquals(9, visit.knocked());
		assertEquals(0, visit.blows());
		assertEquals(P.staysFor(), Visit.resume(P, VisitStage.LET_IN, Double.NaN, 1, 0).timeLeft());
	}

	@Test
	void aProfileThatNeverStopsKnockingIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> new VisitProfile(3, 0, 3, 1, 16, 60, 6, 1, 60, 1, 12, 1, 3, 10));
		assertThrows(IllegalArgumentException.class, () -> new VisitProfile(3, 3, 3, 16, 1, 60, 6, 1, 60, 1, 12, 1, 3, 10));
	}
}
