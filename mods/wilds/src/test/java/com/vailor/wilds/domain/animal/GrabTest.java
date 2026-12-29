package com.vailor.wilds.domain.animal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.animal.Grab.Ending;
import com.vailor.wilds.domain.animal.Grab.Victim;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GrabTest {
	private static final Grab.Rules RULES = new Grab.Rules(60, 80, 20, 0.4, 5, 2, 300);
	private static final double GIRTH = 1.1;

	private static Grab ofPlayer() {
		return new Grab(RULES, true, 20, false);
	}

	/** Ticks until it ends, wounding by {@code wound} whenever the roll does. */
	private static int run(Grab grab, boolean water, double wound, Ending expected) {
		for (int tick = 1; tick < 10_000; tick++) {
			Optional<Ending> ending = grab.tick(water);
			if (ending.isPresent()) {
				assertEquals(expected, ending.get());
				return tick;
			}
			if (grab.hurtsNow()) {
				grab.harmed(wound);
			}
		}
		throw new AssertionError("never ended");
	}

	@Test
	void onlyASuitableVictimIsHeld() {
		assertTrue(Grab.canHold(new Victim(true, false, false, false, 1.08), GIRTH), "a player on foot");
		assertFalse(Grab.canHold(new Victim(false, false, false, false, 1), GIRTH), "dead");
		assertFalse(Grab.canHold(new Victim(true, true, false, false, 1), GIRTH), "creative or spectator");
		assertFalse(Grab.canHold(new Victim(true, false, true, false, 1), GIRTH), "in a boat or riding");
		assertFalse(Grab.canHold(new Victim(true, false, false, true, 1), GIRTH), "just released");
		assertFalse(Grab.canHold(new Victim(true, false, false, false, 4), GIRTH), "too big");
	}

	@Test
	void aRollEndsByItself() {
		assertTrue(run(ofPlayer(), true, 0, Ending.TIRED) <= RULES.roll() + 2);
	}

	@Test
	void withoutWaterItLetsGoAndNeverWounds() {
		Grab grab = ofPlayer();
		for (int i = 0; i < RULES.longestDrag(); i++) {
			assertTrue(grab.tick(false).isEmpty());
			assertFalse(grab.hurtsNow());
		}
		assertEquals(Ending.TIRED, grab.tick(false).orElseThrow());
	}

	@Test
	void onceRollingItDoesNotStartOverWhenItSurfaces() {
		Grab grab = ofPlayer();
		grab.tick(true);
		assertEquals(Grab.Phase.ROLLING, grab.phase());
		assertTrue(run(grab, false, 0, Ending.TIRED) <= RULES.roll() + 2);
	}

	@Test
	void aPlayerLosesNoMoreThanTheLimit() {
		Grab grab = ofPlayer();
		run(grab, true, 4, Ending.HARM_LIMIT);
		assertTrue(grab.harmLeft() <= 0 && grab.harmLeft() > -4);
	}

	@Test
	void preyHasNoSuchProtection() {
		Grab grab = new Grab(RULES, false, 10, false);
		run(grab, true, 50, Ending.TIRED);
	}

	@Test
	void pressingSneakBreaksFreeButHoldingItDoesNot() {
		Grab held = ofPlayer();
		held.tick(true);
		for (int i = 0; i < 50; i++) {
			held.sneak(true);
			assertTrue(held.tick(true).isEmpty(), "holding the key is one press");
		}
		Grab pressed = ofPlayer();
		for (int i = 0; i < RULES.struggles(); i++) {
			assertTrue(pressed.tick(true).isEmpty());
			pressed.sneak(true);
			pressed.sneak(false);
		}
		assertEquals(Ending.STRUGGLED_FREE, pressed.tick(true).orElseThrow());
	}

	@Test
	void sneakingWhenGrabbedIsNotAStruggle() {
		Grab grab = new Grab(new Grab.Rules(60, 80, 20, 0.4, 1, 2, 0), true, 20, true);
		grab.sneak(true);
		assertTrue(grab.tick(true).isEmpty());
	}

	@Test
	void blowsBreakItOff() {
		Grab grab = ofPlayer();
		grab.blow();
		assertTrue(grab.tick(false).isEmpty());
		grab.blow();
		assertEquals(Ending.BEATEN_OFF, grab.tick(false).orElseThrow());
	}

	@Test
	void rulesThatCouldKillOrNeverEndAreRefused() {
		assertThrows(IllegalArgumentException.class, () -> new Grab.Rules(60, 80, 20, 0.9, 5, 2, 0));
		assertThrows(IllegalArgumentException.class, () -> new Grab.Rules(60, 80, 20, Double.NaN, 5, 2, 0));
		assertThrows(IllegalArgumentException.class, () -> new Grab.Rules(0, 80, 20, 0.4, 5, 2, 0));
	}
}
