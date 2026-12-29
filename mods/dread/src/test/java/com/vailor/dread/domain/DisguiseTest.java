package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class DisguiseTest {
	private static final DisguiseProfile P = DisguiseProfile.SEMBLANT;
	private static final double STEP = 0.25;
	private static final double CLOSE = 5;

	/** A terrified player with their back turned, close by, on open ground at night. */
	private static final Encounter TEMPTING = new Encounter(CLOSE, false, new Dread(100), false, false, false);

	private static Encounter unwatched(double distance, double dread) {
		return new Encounter(distance, false, new Dread(dread), false, false, false);
	}

	private static Encounter watched(double distance, double dread) {
		return new Encounter(distance, true, new Dread(dread), false, false, false);
	}

	private static Disguise in(DisguiseStage stage) {
		return Disguise.resume(P, stage, Double.NaN, 0);
	}

	private static DisguiseIntent advanceFor(Disguise disguise, Encounter now, double seconds) {
		DisguiseIntent last = null;
		for (double t = 0; t < seconds; t += STEP) {
			last = disguise.advance(now, STEP);
		}
		return last;
	}

	private static void assertStaysWorn(Encounter now) {
		Disguise disguise = in(DisguiseStage.WORN);
		for (int i = 0; i < 2000; i++) {
			disguise.advance(now, STEP);
			assertEquals(DisguiseStage.WORN, disguise.stage());
			assertFalse(disguise.canStrike());
		}
	}

	@Test
	void shedsForAFrightenedPlayerWhoIsCloseAndLookingAway() {
		Disguise disguise = in(DisguiseStage.WORN);
		assertEquals(DisguiseIntent.SHED, disguise.advance(TEMPTING, STEP));
		assertEquals(DisguiseStage.SHEDDING, disguise.stage());
	}

	@ParameterizedTest
	@ValueSource(doubles = {0, 1, 5, 11, 30})
	void neverShedsForACalmPlayer(double distance) {
		assertStaysWorn(unwatched(distance, P.shedAt() - 0.1));
	}

	@Test
	void neverShedsByDay() {
		assertStaysWorn(new Encounter(CLOSE, false, new Dread(100), true, false, false));
	}

	@Test
	void neverShedsOnProtectedGround() {
		assertStaysWorn(new Encounter(CLOSE, false, new Dread(100), false, true, false));
	}

	@Test
	void neverShedsForAPlayerOnProtectedGround() {
		assertStaysWorn(new Encounter(CLOSE, false, new Dread(100), false, false, true));
	}

	@Test
	void neverShedsWhileWatchedOrFromAfar() {
		assertStaysWorn(watched(CLOSE, 100));
		assertStaysWorn(unwatched(P.shedRange() + 0.1, 100));
	}

	@ParameterizedTest
	@CsvSource({"false,false,false,0", "true,false,false,0", "false,true,false,100", "true,true,true,0", "false,false,true,100"})
	void beingHurtByAPlayerAlwaysShedsIt(boolean daylight, boolean repelled, boolean sheltered, double dread) {
		Disguise disguise = in(DisguiseStage.WORN);
		var now = new Encounter(CLOSE, true, new Dread(dread), daylight, repelled, sheltered);
		disguise.advance(now, STEP);
		disguise.hurtByPlayer();
		assertEquals(DisguiseStage.SHEDDING, disguise.stage());
		assertEquals(DisguiseIntent.SHED, disguise.advance(now, STEP));
	}

	@Test
	void beingHurtAgainDoesNotStartItOver() {
		Disguise disguise = in(DisguiseStage.WORN);
		disguise.hurtByPlayer();
		disguise.advance(TEMPTING, 1);
		disguise.hurtByPlayer();
		assertEquals(P.shedTime() - 1, disguise.timeLeft(), 1e-9);
		Disguise hunting = in(DisguiseStage.HUNTING);
		hunting.hurtByPlayer();
		assertEquals(DisguiseStage.HUNTING, hunting.stage());
	}

	@ParameterizedTest
	@ValueSource(doubles = {0.001, 0.05, 0.25, 0.7})
	void cannotAttackWhileSheddingHoweverShortTheTick(double tick) {
		Disguise disguise = in(DisguiseStage.WORN);
		disguise.hurtByPlayer();
		for (int i = 1; i * tick < P.shedTime() - 1e-6; i++) {
			assertEquals(DisguiseIntent.SHED, disguise.advance(TEMPTING, tick));
			assertFalse(disguise.canStrike());
			assertThrows(IllegalStateException.class, disguise::struck);
		}
		disguise.advance(TEMPTING, tick);
		assertEquals(DisguiseIntent.ATTACK, disguise.advance(TEMPTING, tick));
		assertTrue(disguise.canStrike());
	}

	@Test
	void noTimePassingBringsItNoCloser() {
		Disguise disguise = in(DisguiseStage.WORN);
		disguise.hurtByPlayer();
		for (int i = 0; i < 1000; i++) {
			assertEquals(DisguiseIntent.SHED, disguise.advance(TEMPTING, 0));
		}
		assertThrows(IllegalArgumentException.class, () -> disguise.advance(TEMPTING, -1));
	}

	@Test
	void sheddingShowsSteadyProgress() {
		Disguise disguise = in(DisguiseStage.WORN);
		assertEquals(0, disguise.shedProgress());
		disguise.hurtByPlayer();
		assertEquals(0, disguise.shedProgress());
		disguise.advance(TEMPTING, P.shedTime() / 2);
		assertEquals(0.5, disguise.shedProgress(), 1e-9);
		disguise.advance(TEMPTING, P.shedTime());
		assertEquals(1, disguise.shedProgress());
	}

	@ParameterizedTest
	@EnumSource(DisguiseStage.class)
	void isFeltOnlyOnceTheShapeIsGoing(DisguiseStage stage) {
		Presence felt = in(stage).presence(3, 40, true);
		if (stage == DisguiseStage.WORN) {
			assertEquals(Presence.NONE, felt);
			assertFalse(felt.seen());
			assertEquals(0, felt.weight());
		} else {
			assertEquals(Presence.at(3, 40, true), felt);
		}
	}

	@Test
	void theTellIsThereForAsLongAsItIsWornAndUnwatched() {
		for (boolean daylight : new boolean[] {true, false}) {
			for (boolean repelled : new boolean[] {true, false}) {
				for (boolean sheltered : new boolean[] {true, false}) {
					for (double distance = 0; distance < 48; distance += 3) {
						Disguise disguise = in(DisguiseStage.WORN);
						for (int i = 0; i < 1000; i++) {
							disguise.advance(new Encounter(distance, false, Dread.CALM, daylight, repelled, sheltered), STEP);
							assertTrue(disguise.isStaring());
						}
						disguise.advance(new Encounter(distance, true, Dread.CALM, daylight, repelled, sheltered), STEP);
						assertFalse(disguise.isStaring(), "stared back at someone watching");
					}
				}
			}
		}
	}

	@Test
	void actsLikeAnAnimalWhenWatchedOrAlone() {
		Disguise disguise = in(DisguiseStage.WORN);
		assertEquals(DisguiseIntent.ACT_NATURAL, advanceFor(disguise, watched(30, 100), 2 * P.visitEvery()));
		assertEquals(DisguiseIntent.ACT_NATURAL, advanceFor(disguise, Encounter.withNobody(false, false, false), 5));
	}

	@Test
	void driftsBackOverMinutesNotSeconds() {
		Disguise disguise = in(DisguiseStage.WORN);
		assertEquals(DisguiseIntent.STARE, advanceFor(disguise, unwatched(30, 0), P.visitEvery() - 1));
		assertEquals(DisguiseIntent.DRIFT, advanceFor(disguise, unwatched(30, 0), 1));
		assertEquals(DisguiseIntent.DRIFT, disguise.advance(unwatched(P.visitRange() + 1, 0), STEP));
		assertEquals(DisguiseIntent.STARE, disguise.advance(unwatched(P.visitRange(), 0), STEP), "near enough");
		assertEquals(DisguiseIntent.STARE, advanceFor(disguise, unwatched(30, 0), P.visitEvery() - 1), "the player walked on");
		assertTrue(P.visitEvery() >= 60);
	}

	@Test
	void doesNotFollowAPlayerOntoProtectedGroundAndLeavesItIfThere() {
		Disguise disguise = in(DisguiseStage.WORN);
		var sheltered = new Encounter(30, false, Dread.CALM, false, false, true);
		assertEquals(DisguiseIntent.STARE, advanceFor(disguise, sheltered, 2 * P.visitEvery()));
		assertEquals(DisguiseIntent.LEAVE, disguise.advance(new Encounter(30, true, Dread.CALM, false, true, true), STEP));
		assertEquals(DisguiseIntent.LEAVE, disguise.advance(Encounter.withNobody(false, true, true), STEP));
	}

	@Test
	void doesNotFreezeWhenLookedAtOnceHunting() {
		assertEquals(DisguiseIntent.ATTACK, in(DisguiseStage.HUNTING).advance(watched(CLOSE, 0), STEP));
	}

	@ParameterizedTest
	@CsvSource({"true,false,false,5", "false,true,false,5", "false,false,true,5", "false,false,false,41"})
	void breaksOffAtDawnAtProtectedGroundOrWhenOutrun(boolean daylight, boolean repelled, boolean sheltered, double distance) {
		Disguise disguise = in(DisguiseStage.HUNTING);
		assertEquals(DisguiseIntent.FLEE,
				disguise.advance(new Encounter(distance, false, new Dread(100), daylight, repelled, sheltered), STEP));
		assertEquals(DisguiseStage.SLIPPING_AWAY, disguise.stage());
	}

	@Test
	void breaksOffWhenItsPlayerIsGone() {
		Disguise disguise = in(DisguiseStage.HUNTING);
		disguise.advance(Encounter.withNobody(false, false, false), STEP);
		assertEquals(DisguiseStage.SLIPPING_AWAY, disguise.stage());
	}

	@Test
	void breaksOffAfterAFewBlows() {
		Disguise disguise = in(DisguiseStage.HUNTING);
		for (int i = 1; i < P.blows(); i++) {
			disguise.struck();
			assertEquals(DisguiseStage.HUNTING, disguise.stage());
			assertEquals(i, disguise.blowsLanded());
		}
		disguise.struck();
		assertEquals(DisguiseStage.SLIPPING_AWAY, disguise.stage());
		assertEquals(DisguiseIntent.FLEE, disguise.advance(TEMPTING, STEP));
		assertFalse(disguise.canStrike());
	}

	@Test
	void changesShapeOnlyRestedFarOffAndUnseen() {
		Disguise disguise = in(DisguiseStage.SLIPPING_AWAY);
		assertThrows(IllegalStateException.class, disguise::changedShape);
		assertEquals(DisguiseIntent.HIDE, disguise.advance(unwatched(P.hideRange(), 0), STEP));
		assertThrows(IllegalStateException.class, disguise::changedShape);
		assertEquals(DisguiseIntent.CHANGE_SHAPE, advanceFor(disguise, unwatched(30, 0), P.rest()));
		assertEquals(DisguiseIntent.FLEE, disguise.advance(watched(30, 0), STEP));
		assertThrows(IllegalStateException.class, disguise::changedShape, "changed in plain sight");
		assertEquals(DisguiseIntent.FLEE, disguise.advance(unwatched(P.hideRange() - 1, 0), STEP));
		assertThrows(IllegalStateException.class, disguise::changedShape, "changed right beside the player");
		assertEquals(DisguiseIntent.CHANGE_SHAPE, disguise.advance(unwatched(30, 0), STEP));
		disguise.changedShape();
		assertEquals(DisguiseStage.WORN, disguise.stage());
		assertEquals(P.visitEvery(), disguise.timeLeft());
	}

	@ParameterizedTest
	@EnumSource(DisguiseStage.class)
	void resumesWhereItLeftOff(DisguiseStage stage) {
		Disguise before = in(stage);
		before.advance(Encounter.withNobody(true, false, false), 0.5);
		Disguise after = Disguise.resume(P, DisguiseStage.byName(before.stage().name()), before.timeLeft(), before.blowsLanded());
		assertEquals(before.stage(), after.stage());
		assertEquals(before.timeLeft(), after.timeLeft());
	}

	@Test
	void badSavedValuesAreMadeSafe() {
		assertEquals(DisguiseStage.WORN, DisguiseStage.byName("no_such_stage"));
		assertEquals(P.rest(), Disguise.resume(P, DisguiseStage.SLIPPING_AWAY, 1e9, 0).timeLeft());
		assertEquals(P.shedTime(), Disguise.resume(P, DisguiseStage.SHEDDING, Double.NaN, 0).timeLeft());
		assertEquals(0, Disguise.resume(P, DisguiseStage.WORN, -5, -5).blowsLanded());
		Disguise disguise = Disguise.resume(P, DisguiseStage.HUNTING, 0, 99);
		assertEquals(DisguiseStage.HUNTING, disguise.stage());
		disguise.struck();
		assertNotEquals(DisguiseStage.HUNTING, disguise.stage());
	}

	@Test
	void aProfileThatBreaksTheRulesIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> new DisguiseProfile(10, 90, 12, 0, 2, 3, 40, 20, 30), "sheds for calm players");
		assertThrows(IllegalArgumentException.class, () -> new DisguiseProfile(10, 90, 12, 60, 0, 3, 40, 20, 30), "sheds in no time");
		assertThrows(IllegalArgumentException.class, () -> new DisguiseProfile(10, 90, 50, 60, 2, 3, 40, 20, 30), "sheds for lost players");
	}
}
