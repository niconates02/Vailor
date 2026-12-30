package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ProwlTest {
	private static final double LOOK = 0.25;
	private static final double LONG = 100_000;
	private Prowl prowl = new Prowl(LONG);

	private static Prowling at(double distance, boolean seen) {
		return new Prowling(distance, seen, false, Dread.CALM, false, false, false, false, true);
	}

	private static Prowling afraid(double distance) {
		return new Prowling(distance, false, false, new Dread(100), false, false, false, false, true);
	}

	private static Prowling met() {
		return new Prowling(7, true, true, Dread.CALM, false, false, false, false, true);
	}

	private static Prowling sheltered(double distance, boolean seen) {
		return new Prowling(distance, seen, false, Dread.CALM, true, false, false, false, true);
	}

	private static Prowling cutOff() {
		return new Prowling(10, true, false, Dread.CALM, false, false, false, true, true);
	}

	private static Prowling hallowed() {
		return new Prowling(20, true, false, Dread.CALM, false, false, true, false, true);
	}

	private static Prowling givenAway(boolean seen) {
		return new Prowling(25, seen, false, Dread.CALM, false, false, false, false, false);
	}

	private ProwlIntent pass(double seconds, Prowling now) {
		ProwlIntent last = null;
		for (double t = 0; t < seconds; t += LOOK) {
			last = prowl.advance(now, LOOK);
		}
		return last;
	}

	private void hunt() {
		prowl.advance(met(), LOOK);
		pass(2, at(7, true));
		assertTrue(prowl.canStrike());
	}

	@Test
	void unseenItComesNearerButNeverTooNear() {
		assertEquals(ProwlIntent.LURK, pass(60, at(30, false)));
		assertEquals(24, prowl.keeps(), 0.1);
		pass(600, at(20, false));
		assertEquals(Prowl.NEAREST, prowl.keeps());
		assertEquals(ProwlStage.STALKING, prowl.stage());
	}

	@Test
	void toSomebodyAfraidItComesFaster() {
		pass(60, afraid(30));
		assertEquals(Prowl.NEAREST, prowl.keeps());
	}

	@Test
	void aLookHoldsItAndTwoSecondsSendItOutOfSightAndBack() {
		pass(100, at(20, false));
		double before = prowl.keeps();
		assertEquals(ProwlIntent.HOLD, pass(1.75, at(20, true)));
		assertEquals(before, prowl.keeps());
		assertEquals(ProwlIntent.HIDE, prowl.advance(at(20, true), LOOK));
		assertEquals(before + 6, prowl.keeps(), 1.0E-9);
		assertEquals(ProwlIntent.HIDE, pass(5.5, at(20, false)));
		assertEquals(ProwlIntent.LURK, pass(1, at(20, false)));
	}

	@Test
	void shortLooksDoNotAddUp() {
		for (int i = 0; i < 20; i++) {
			assertEquals(ProwlIntent.HOLD, pass(1.5, at(20, true)));
			assertEquals(ProwlIntent.LURK, pass(0.25, at(20, false)));
		}
	}

	@Test
	void whoeverWalksUpToItIsHuntedAfterAMoment() {
		assertEquals(ProwlIntent.HOLD, prowl.advance(met(), LOOK));
		assertEquals(ProwlStage.HUNTING, prowl.stage());
		assertFalse(prowl.canStrike());
		assertThrows(IllegalStateException.class, prowl::struck);
		assertEquals(ProwlIntent.CHASE, pass(1.5, at(7, true)));
	}

	@Test
	void aBlowMakesItKnownAndAWalkDoesNot() {
		prowl.advance(met(), LOOK);
		assertFalse(prowl.isKnown());
		prowl.struckBySomebody();
		assertTrue(prowl.isKnown());
		prowl = new Prowl(LONG);
		hunt();
		prowl.struck();
		assertTrue(prowl.isKnown());
	}

	@Test
	void threeBlowsWithTimeBetweenThemAndItGoes() {
		hunt();
		for (int i = 1; i <= Prowl.BLOWS; i++) {
			prowl.struck();
			assertFalse(prowl.canStrike());
			if (i < Prowl.BLOWS) {
				assertEquals(ProwlIntent.HOLD, pass(1.25, at(2, true)));
				assertEquals(ProwlIntent.CHASE, pass(0.5, at(2, true)));
			}
		}
		assertEquals(ProwlStage.LEAVING, prowl.stage());
		assertEquals(ProwlIntent.GO, prowl.advance(at(5, true), LOOK));
		assertEquals(ProwlIntent.VANISH, prowl.advance(at(5, false), LOOK));
	}

	@Test
	void lightEndsAHuntAtOnceAndAStalkAfterAWhile() {
		hunt();
		prowl.advance(sheltered(5, true), LOOK);
		assertEquals(ProwlStage.LEAVING, prowl.stage());
		prowl = new Prowl(LONG);
		pass(7.5, sheltered(20, false));
		assertEquals(ProwlStage.STALKING, prowl.stage());
		pass(1, at(20, false));
		pass(7.5, sheltered(20, false));
		assertEquals(ProwlStage.STALKING, prowl.stage());
		pass(0.75, sheltered(20, false));
		assertEquals(ProwlStage.LEAVING, prowl.stage());
	}

	@Test
	void protectedGroundEndsEverythingAtOnce() {
		prowl.advance(hallowed(), LOOK);
		assertEquals(ProwlStage.LEAVING, prowl.stage());
	}

	@Test
	void withoutAWayItGivesUp() {
		hunt();
		pass(4.5, cutOff());
		assertEquals(ProwlStage.HUNTING, prowl.stage());
		pass(1, cutOff());
		assertEquals(ProwlStage.LEAVING, prowl.stage());
	}

	@Test
	void noHuntLastsForEver() {
		hunt();
		pass(41, at(10, true));
		assertEquals(ProwlStage.LEAVING, prowl.stage());
	}

	@Test
	void itImitatesOnlyFromAfarAndOnlyUnseen() {
		prowl = new Prowl(0);
		assertEquals(ProwlIntent.LURK, prowl.advance(at(19, false), LOOK));
		assertEquals(ProwlIntent.HOLD, prowl.advance(at(25, true), LOOK));
		assertEquals(ProwlIntent.TAKE_SHAPE, prowl.advance(at(25, false), LOOK));
		prowl.imitate(10);
		assertEquals(ProwlIntent.SHOW, pass(9, at(25, true)));
		assertEquals(Presence.NONE, prowl.presence(5, 40, true));
		assertEquals(ProwlIntent.HIDE, pass(2, at(25, true)));
		assertEquals(ProwlStage.IMITATING, prowl.stage());
		assertEquals(ProwlIntent.HIDE, prowl.advance(at(25, false), LOOK));
		assertEquals(ProwlStage.STALKING, prowl.stage());
	}

	@Test
	void noShapeBeforeItsTime() {
		assertThrows(IllegalStateException.class, () -> prowl.imitate(10));
	}

	@Test
	void theRealOneComingEndsTheShape() {
		prowl = new Prowl(0);
		prowl.imitate(20);
		assertEquals(ProwlIntent.HIDE, prowl.advance(givenAway(true), LOOK));
		prowl.advance(givenAway(false), LOOK);
		assertEquals(ProwlStage.STALKING, prowl.stage());
	}

	@Test
	void whereItCannotHideAllOfItGoes() {
		prowl = new Prowl(0);
		prowl.imitate(5);
		assertEquals(ProwlIntent.VANISH, pass(15, at(25, true)));
	}

	@Test
	void comingToTheShapeOrHurtingItEndsIt() {
		prowl = new Prowl(0);
		prowl.imitate(20);
		prowl.advance(met(), LOOK);
		assertEquals(ProwlStage.HUNTING, prowl.stage());
		prowl = new Prowl(0);
		prowl.imitate(20);
		prowl.struckBySomebody();
		assertEquals(ProwlStage.HUNTING, prowl.stage());
		prowl = new Prowl(0);
		prowl.imitate(20);
		prowl.hurt();
		assertEquals(ProwlStage.STALKING, prowl.stage());
	}

	@Test
	void aSavedOneGoesOnWithoutItsShape() {
		assertEquals(ProwlStage.STALKING, ProwlStage.byName("IMITATING"));
		assertEquals(ProwlStage.HUNTING, ProwlStage.byName("HUNTING"));
		assertEquals(ProwlStage.STALKING, ProwlStage.byName("nonsense"));
		Prowl back = Prowl.resume(ProwlStage.HUNTING, Double.NaN, 99, true, Double.NaN);
		assertEquals(Prowl.FARTHEST, back.keeps());
		assertEquals(Prowl.BLOWS - 1, back.blows());
		assertTrue(back.isKnown());
	}
}
