package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LurkTest {
	private static final LurkProfile PROFILE = LurkProfile.UNDERMIRE;
	private static final double STEP = 0.05;
	private static final Spot HERE = new Spot(0, 60, 0);
	private static final Spot FAR = new Spot(12, 60, 0);
	private static final Spot NEAR = new Spot(2, 60, 0);

	private final Lurk lurk = new Lurk(PROFILE);

	private static Surroundings at(Spot here) {
		return new Surroundings(here, true, false, true, false);
	}

	private static Surroundings dry() {
		return new Surroundings(HERE, false, false, true, false);
	}

	private static Surroundings driven() {
		return new Surroundings(HERE, true, true, true, false);
	}

	private List<LurkIntent> pass(Lurk lurk, Surroundings now, double seconds) {
		List<LurkIntent> intents = new ArrayList<>();
		for (double t = 0; t < seconds - STEP / 2; t += STEP) {
			intents.add(lurk.advance(now, STEP));
		}
		return intents;
	}

	private static Lurk in(LurkStage stage, Spot target) {
		return Lurk.resume(PROFILE, stage, Double.NaN, 80, 8, Optional.of(target));
	}

	@Test
	void louderAndNearerNoisesMakeItSurer() {
		assertTrue(certaintyAfter(new Noise(FAR, 32)) > certaintyAfter(new Noise(FAR, 20)));
		assertTrue(certaintyAfter(new Noise(NEAR, 20)) > certaintyAfter(new Noise(FAR, 20)));
		assertTrue(certaintyAfter(Noise.inWater(FAR, 20)) > certaintyAfter(new Noise(FAR, 20)));
	}

	private static double certaintyAfter(Noise noise) {
		Lurk listener = new Lurk(PROFILE);
		listener.hear(noise, HERE);
		return listener.certainty();
	}

	@Test
	void doesNotHearWhatDoesNotReachIt() {
		lurk.hear(new Noise(FAR, 12), HERE);
		assertEquals(0, lurk.certainty());
		assertEquals(Optional.empty(), lurk.target());
	}

	@Test
	void certaintyNeverPassesCertain() {
		for (int i = 0; i < 20; i++) {
			lurk.hear(new Noise(HERE, 500), HERE);
		}
		assertEquals(LurkProfile.CERTAIN, lurk.certainty());
	}

	@Test
	void noisesAddUpAndQuietLetsItForget() {
		lurk.hear(new Noise(NEAR, 10), HERE);
		double once = lurk.certainty();
		lurk.hear(new Noise(NEAR, 10), HERE);
		assertEquals(2 * once, lurk.certainty(), 1e-9);
		pass(lurk, at(HERE), 1);
		assertEquals(2 * once - PROFILE.fade(), lurk.certainty(), 1e-6);
		pass(lurk, at(HERE), 60);
		assertEquals(0, lurk.certainty());
		assertEquals(LurkStage.SETTLED, lurk.stage());
		assertEquals(Optional.empty(), lurk.target(), "remembers a place it has given up");
	}

	@Test
	void nothingHappensInSilence() {
		assertTrue(pass(lurk, at(HERE), 300).stream().allMatch(intent -> intent == LurkIntent.LIE_STILL));
	}

	@Test
	void aFaintNoiseIsNotWorthStirringFor() {
		lurk.hear(new Noise(new Spot(9, 60, 0), 10), HERE);
		pass(lurk, at(HERE), 1);
		assertEquals(LurkStage.SETTLED, lurk.stage());
	}

	@Test
	void aimsAtTheLastNoiseWhereverItWas() {
		lurk.hear(new Noise(NEAR, 32), HERE);
		lurk.hear(new Noise(FAR, 32), HERE);
		assertEquals(Optional.of(FAR), lurk.target());
	}

	@Test
	void takesOneStepAtATimeHoweverSureItIs() {
		lurk.feel(NEAR);
		List<LurkStage> stages = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			stages.add(lurk.stage());
			lurk.advance(at(HERE), STEP);
		}
		assertEquals(List.of(LurkStage.SETTLED, LurkStage.LISTENING, LurkStage.CLOSING, LurkStage.RISING), stages);
	}

	@Test
	void slamsOnceAndOnlyAfterTheWholeRise() {
		lurk.feel(NEAR);
		List<LurkIntent> intents = pass(lurk, at(HERE), 30);
		assertEquals(1, intents.stream().filter(intent -> intent == LurkIntent.SLAM).count());
		long rising = intents.stream().filter(intent -> intent == LurkIntent.REAR_UP).count();
		assertEquals(PROFILE.riseTime() / STEP, rising, 1);
		int slam = intents.indexOf(LurkIntent.SLAM);
		assertEquals(LurkIntent.REAR_UP, intents.get(slam - 1));
		assertEquals(LurkIntent.GATHER, intents.get(slam + 1));
	}

	@Test
	void doesNotRiseUntilItIsBesideTheSpot() {
		Lurk closing = in(LurkStage.CLOSING, FAR);
		assertEquals(LurkIntent.CLOSE_IN, closing.advance(at(HERE), STEP));
		assertEquals(LurkIntent.REAR_UP, closing.advance(at(new Spot(9.5, 57, 0)), STEP));
	}

	@Test
	void doesNotRiseWithoutHeadroom() {
		Lurk closing = in(LurkStage.CLOSING, NEAR);
		var underABridge = new Surroundings(HERE, true, false, false, false);
		assertTrue(pass(closing, underABridge, 60).stream().noneMatch(i -> i == LurkIntent.REAR_UP || i == LurkIntent.SLAM));
		assertEquals(LurkStage.SETTLED, closing.stage());
	}

	@Test
	void aRiseCannotBeSteered() {
		Lurk rising = in(LurkStage.RISING, NEAR);
		rising.hear(new Noise(FAR, 32), HERE);
		rising.feel(FAR);
		assertEquals(Optional.of(NEAR), rising.target());
	}

	@Test
	void givesUpTheApproachWhenItGoesQuiet() {
		Lurk closing = in(LurkStage.CLOSING, FAR);
		pass(closing, at(HERE), (80 - PROFILE.stirAt()) / PROFILE.fade() + 1);
		assertEquals(LurkStage.LISTENING, closing.stage());
	}

	@Test
	void isLessSureAfterABlow() {
		Lurk rising = in(LurkStage.RISING, NEAR);
		pass(rising, at(HERE), PROFILE.riseTime());
		assertEquals(LurkStage.SPENT, rising.stage());
		assertEquals(PROFILE.afterSlam(), rising.certainty());
		pass(rising, at(HERE), PROFILE.gatherTime() + STEP);
		assertEquals(LurkStage.LISTENING, rising.stage());
	}

	@Test
	void creepsOnlyWhileNobodyLooks() {
		Lurk listening = Lurk.resume(PROFILE, LurkStage.LISTENING, 0, 40, 8, Optional.of(FAR));
		assertEquals(LurkIntent.CREEP, listening.advance(at(HERE), STEP));
		assertEquals(LurkIntent.LISTEN, listening.advance(new Surroundings(HERE, true, false, true, true), STEP));
	}

	@Test
	void driesOutOnLandAndStaysUnderUntilSoakedAndRested() {
		Lurk closing = in(LurkStage.CLOSING, new Spot(500, 60, 0));
		for (double t = 0; t < PROFILE.driesIn() - 1; t += STEP) {
			closing.feel(new Spot(500, 60, 0));
			closing.advance(dry(), STEP);
		}
		assertEquals(LurkStage.CLOSING, closing.stage());
		pass(closing, dry(), 1.1);
		assertEquals(LurkStage.RETREATING, closing.stage());
		pass(closing, dry(), 60);
		assertEquals(LurkStage.RETREATING, closing.stage(), "rested on dry land");
		pass(closing, at(HERE), PROFILE.driesIn() / 2 + PROFILE.hideTime() - 1);
		assertEquals(LurkStage.RETREATING, closing.stage());
		pass(closing, at(HERE), 1.2);
		assertEquals(LurkStage.SETTLED, closing.stage());
		assertEquals(PROFILE.driesIn(), closing.wetness());
	}

	@Test
	void finishesABlowBeforeItDriesOut() {
		Lurk rising = Lurk.resume(PROFILE, LurkStage.RISING, Double.NaN, 80, 0.1, Optional.of(NEAR));
		assertTrue(pass(rising, dry(), PROFILE.riseTime() + STEP).contains(LurkIntent.SLAM));
	}

	@ParameterizedTest
	@EnumSource(LurkStage.class)
	void fireOrProtectedGroundDrivesItUnderFromAnything(LurkStage stage) {
		Lurk lurk = in(stage, NEAR);
		assertTrue(pass(lurk, driven(), 60).stream().allMatch(intent -> intent == LurkIntent.GO_UNDER));
		lurk.feel(NEAR);
		lurk.hear(new Noise(NEAR, 32), HERE);
		assertEquals(LurkStage.RETREATING, lurk.stage());
		assertNotEquals(LurkProfile.CERTAIN, lurk.certainty());
	}

	@ParameterizedTest
	@EnumSource(LurkStage.class)
	void onlyASettledOneIsNotFelt(LurkStage stage) {
		assertEquals(stage == LurkStage.SETTLED, in(stage, NEAR).presence(3, 40, true).equals(Presence.NONE));
	}

	@Test
	void progressRunsFromNoneToAll() {
		Lurk rising = in(LurkStage.RISING, NEAR);
		assertEquals(0, rising.progress());
		pass(rising, at(HERE), PROFILE.riseTime() / 2);
		assertEquals(0.5, rising.progress(), 0.05);
		assertEquals(0, new Lurk(PROFILE).progress());
	}

	@ParameterizedTest
	@EnumSource(LurkStage.class)
	void resumesWhereItWas(LurkStage stage) {
		double time = PROFILE.timeIn(stage) / 2;
		Lurk again = Lurk.resume(PROFILE, stage, time, 33, 4, Optional.of(FAR));
		assertEquals(stage, again.stage());
		assertEquals(time, again.timeLeft());
		assertEquals(33, again.certainty());
		assertEquals(4, again.wetness());
		assertEquals(Optional.of(FAR), again.target());
	}

	@Test
	void resumesSensiblyFromNonsense() {
		Lurk again = Lurk.resume(PROFILE, LurkStage.RISING, 900, -5, Double.NaN, Optional.of(NEAR));
		assertEquals(PROFILE.riseTime(), again.timeLeft());
		assertEquals(0, again.certainty());
		assertEquals(PROFILE.driesIn(), again.wetness());
		assertEquals(LurkStage.SETTLED, Lurk.resume(PROFILE, LurkStage.RISING, 1, 50, 8, Optional.empty()).stage());
		assertEquals(LurkStage.SETTLED, LurkStage.byName("no such stage"));
	}

	@Test
	void refusesATemperamentThatCannotWork() {
		assertThrows(IllegalArgumentException.class, () -> new LurkProfile(100, 6, 60, 15, 30, 3, 1, 2, 8, 12));
		assertThrows(IllegalArgumentException.class, () -> new LurkProfile(100, 0, 15, 60, 30, 3, 1, 2, 8, 12));
		assertThrows(IllegalArgumentException.class, () -> new LurkProfile(100, 6, 15, 60, 30, 3, 0, 2, 8, 12));
		assertThrows(IllegalArgumentException.class, () -> new Noise(HERE, 0));
	}
}
