package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DouseTest {
	private static final DouseProfile P = DouseProfile.SNUFFWICK;
	private static final double STEP = 0.25;
	private static final Gloom ALONE = new Gloom(false, false, 0, false, false, false);
	private static final Gloom FLAME_FAR = new Gloom(true, false, 0, true, false, false);
	private static final Gloom FLAME_NEAR = new Gloom(true, true, 0, true, true, false);
	private static final Gloom PLAYER_IN_DARK = new Gloom(true, false, 0, false, false, false);
	private static final Gloom PLAYER_IN_LIGHT = new Gloom(true, true, 0, false, false, false);

	private static Douse in(DouseStage stage) {
		return Douse.resume(P, stage, 0, 0, 0);
	}

	private static Gloom litBy(int light) {
		return new Gloom(true, false, light, false, false, false);
	}

	private static DouseIntent advanceFor(Douse douse, Gloom now, double seconds) {
		DouseIntent last = null;
		for (double t = 0; t < seconds; t += STEP) {
			last = douse.advance(now, STEP);
		}
		return last;
	}

	@Test
	void aFlameGuttersBeforeItGoesOut() {
		Douse douse = new Douse(P);
		assertEquals(DouseIntent.LURK, douse.advance(ALONE, STEP));
		assertEquals(DouseIntent.GROPE, douse.advance(FLAME_FAR, STEP));
		assertEquals(DouseIntent.DRAW, douse.advance(FLAME_NEAR, STEP));
		assertEquals(DouseIntent.DRAW, advanceFor(douse, FLAME_NEAR, P.drawTime() - STEP));
		assertTrue(douse.drawn() > 0.8);
		assertEquals(DouseIntent.SNUFF, douse.advance(FLAME_NEAR, STEP));
		assertEquals(1, douse.snuffed());
		assertEquals(DouseIntent.LURK, advanceFor(douse, FLAME_NEAR, P.between() - STEP), "no pause before the next");
		assertEquals(DouseIntent.DRAW, douse.advance(FLAME_NEAR, STEP));
	}

	@Test
	void neverPutsOutMoreThanItsFill() {
		Douse douse = new Douse(P);
		int out = 0;
		for (int i = 0; i < 4000; i++) {
			out += douse.advance(FLAME_NEAR, STEP) == DouseIntent.SNUFF ? 1 : 0;
		}
		assertEquals(P.mostSnuffed(), out);
		assertFalse(douse.isHungry());
	}

	@Test
	void comesOnlyForSomebodyInTheDarkWithNoLightLeft() {
		assertEquals(DouseIntent.CLOSE_IN, in(DouseStage.LURKING).advance(PLAYER_IN_DARK, STEP));
		for (DouseStage stage : new DouseStage[] {DouseStage.LURKING, DouseStage.GROPING, DouseStage.CLOSING}) {
			Douse douse = in(stage);
			assertEquals(DouseIntent.LURK, advanceFor(douse, PLAYER_IN_LIGHT, 60));
			assertFalse(douse.canTouch(false));
		}
	}

	@Test
	void goodLightOnThePlayerStopsTheVeryTouch() {
		Douse douse = in(DouseStage.CLOSING);
		assertTrue(douse.canTouch(false));
		assertFalse(douse.canTouch(true));
	}

	@ParameterizedTest
	@EnumSource(value = DouseStage.class, names = {"LURKING", "GROPING", "CLOSING"})
	void lightDrivesItBackForAWhile(DouseStage start) {
		Douse douse = in(start);
		douse.advance(litBy(P.bearable()), STEP);
		assertFalse(douse.stage() == DouseStage.RECOILING, "fled from light it can bear");
		assertEquals(DouseIntent.RECOIL, douse.advance(litBy(P.bearable() + 1), STEP));
		assertEquals(DouseIntent.RECOIL, advanceFor(douse, PLAYER_IN_DARK, P.recoilFor() - STEP));
		assertEquals(DouseIntent.CLOSE_IN, douse.advance(PLAYER_IN_DARK, STEP));
	}

	@Test
	void hasEnoughAfterBeingDrivenBackOftenEnough() {
		Douse douse = new Douse(P);
		for (int i = 0; i < P.retreats(); i++) {
			douse.advance(litBy(15), STEP);
			assertEquals(DouseStage.RECOILING, douse.stage());
			advanceFor(douse, PLAYER_IN_DARK, P.recoilFor());
		}
		assertEquals(DouseStage.LEAVING, douse.stage());
	}

	@Test
	void oneTouchSendsItBack() {
		Douse douse = in(DouseStage.CLOSING);
		douse.touched();
		assertFalse(douse.canTouch(false));
		assertEquals(DouseIntent.RECOIL, douse.advance(PLAYER_IN_DARK, STEP));
	}

	@Test
	void aFlameTakenFromItIsNotCounted() {
		Douse douse = in(DouseStage.GROPING);
		douse.advance(FLAME_NEAR, STEP);
		douse.lostFlame();
		assertEquals(0, douse.snuffed());
		assertEquals(DouseIntent.LURK, douse.advance(FLAME_NEAR, STEP));
	}

	@ParameterizedTest
	@EnumSource(DouseStage.class)
	void protectedGroundEndsTheVisit(DouseStage start) {
		assertEquals(DouseIntent.LEAVE, in(start).advance(new Gloom(true, false, 0, true, true, true), STEP));
	}

	@Test
	void badSavedValuesAreMadeSafe() {
		assertEquals(DouseStage.LURKING, DouseStage.byName("no_such_stage"));
		Douse douse = Douse.resume(P, DouseStage.DRAWING, Double.NaN, 99, -3);
		assertEquals(DouseStage.GROPING, douse.stage());
		assertEquals(P.mostSnuffed(), douse.snuffed());
		assertEquals(0, douse.retreats());
	}

	@Test
	void aProfileThatNothingStopsIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> new DouseProfile(15, 2, 5, 12, 8, 4));
		assertThrows(IllegalArgumentException.class, () -> new DouseProfile(7, 2, 5, 12, 8, 0));
	}
}
