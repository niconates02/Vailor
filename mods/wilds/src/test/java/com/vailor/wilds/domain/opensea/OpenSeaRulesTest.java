package com.vailor.wilds.domain.opensea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.Spot;
import org.junit.jupiter.api.Test;

class OpenSeaRulesTest {
	private static final Escort ESCORT = new Escort(3.5, 0.12);

	private static double climbedIn(int beats, boolean rising) {
		double climbed = 0;
		for (double time = 0; time * Drift.BEAT_SPEED < beats * 2 * Math.PI; time++) {
			climbed += Drift.climb(Drift.beat(time, 0), rising);
		}
		return climbed;
	}

	@Test
	void aJellyfishRisesOnlyWhenItWantsTo() {
		assertTrue(climbedIn(5, true) > 1, "rose " + climbedIn(5, true));
		assertTrue(climbedIn(5, false) < -0.5, "sank " + climbedIn(5, false));
	}

	@Test
	void theBeatRunsOnForYears() {
		double late = 24000.0 * 365 * 20;
		double step = Drift.beat(late + 1, 1) - Drift.beat(late, 1);
		assertTrue(Math.abs(step - Drift.BEAT_SPEED) < 1e-6 || step < 0, "step " + step);
		assertTrue(Drift.beat(late, 6) >= 0 && Drift.beat(late, 6) < 63);
	}

	@Test
	void theCurrentBringsEverybodyBack() {
		double east = 0;
		double south = 0;
		double farthest = 0;
		for (int time = 0; time < 9000; time++) {
			east += Drift.east(time, 0);
			south += Drift.south(time, 0);
			farthest = Math.max(farthest, Math.hypot(east, south));
		}
		assertEquals(0, Math.hypot(east, south), 0.1);
		assertTrue(farthest > 20 && farthest < 80, "went " + farthest);
	}

	@Test
	void theBellGlowsByNightOnly() {
		assertEquals(0, NightGlow.at(15));
		assertEquals(1, NightGlow.at(4));
		float dusk = NightGlow.at(9);
		assertTrue(dusk > 0 && dusk < 1);
	}

	@Test
	void anOctopusLooksLikeItsGround() {
		assertEquals(1, Camouflage.lookFor(0xF7E9A3), "sand");
		assertEquals(0, Camouflage.lookFor(0x993333), "red coral");
		assertEquals(2, Camouflage.lookFor(0xF27FA5), "pink coral");
	}

	@Test
	void aSomersaultComesRound() {
		assertEquals(0, Somersault.turned(0));
		assertEquals(Math.PI, Somersault.turned(Somersault.LASTS / 2.0), 1e-9);
		assertEquals(2 * Math.PI, Somersault.turned(Somersault.LASTS + 20), 1e-9);
		assertEquals(2 * Math.PI * Somersault.RADIUS, Somersault.speed() * Somersault.LASTS, 1e-9);
	}

	@Test
	void anEscortSwimsBesideAndNotThroughTheSwimmer() {
		// The swimmer goes east, the animal is north of them and a little behind.
		Escort.Plan plan = ESCORT.plan(new Spot(-2, 0, -3), new Spot(0, 0, 0), 0.12, 0);
		assertEquals(-3.5, plan.z(), 1e-9);
		assertTrue(plan.x() > -2 && plan.pace() > 1, "falls behind: " + plan);
		assertTrue(ESCORT.plan(new Spot(4, 0, -3), new Spot(0, 0, 0), 0.12, 0).pace() < 1, "runs ahead");
	}

	@Test
	void anEscortCirclesWhoeverWaits() {
		double x = 6;
		double z = 0;
		double turned = 0;
		for (int i = 0; i < 400; i++) {
			Escort.Plan plan = ESCORT.plan(new Spot(x, 0, z), new Spot(0, 0, 0), 0, 0);
			double before = Math.atan2(z, x);
			double way = Math.hypot(plan.x() - x, plan.z() - z);
			x += (plan.x() - x) / way * 0.12;
			z += (plan.z() - z) / way * 0.12;
			turned += Math.IEEEremainder(Math.atan2(z, x) - before, 2 * Math.PI);
		}
		assertTrue(Math.abs(turned) > 2 * Math.PI, "turned " + turned);
		assertTrue(Math.hypot(x, z) > 2 && Math.hypot(x, z) < 5, "at " + Math.hypot(x, z));
		assertThrows(IllegalArgumentException.class, () -> new Escort(0, 1));
	}

	@Test
	void aSquidOpensClapsAndGlides() {
		double way = 0;
		double fastest = 0;
		double widest = 0;
		for (int i = 0; i < 100; i++) {
			double stroke = SquidStroke.at(i, 100, 0);
			way += SquidStroke.pace(stroke) / 100;
			fastest = Math.max(fastest, SquidStroke.pace(stroke));
			widest = Math.max(widest, SquidStroke.open(stroke));
			assertTrue(SquidStroke.open(stroke) < 0.5 || SquidStroke.pace(stroke) == 0.3 || stroke < 0.45, "pushes with open arms at " + stroke);
		}
		assertTrue(way > 0.6 && way < 1.1, "its usual speed is off by " + way);
		assertTrue(fastest > 2.5 && widest > 0.95, fastest + " " + widest);
		assertEquals(SquidStroke.at(10, 100, 0.5), SquidStroke.at(60, 100, 0), 1e-9);
	}
}
