package com.vailor.encore.domain.iceologer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.encore.domain.iceologer.IceFall.Stage;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class IceRulesTest {
	private static final double WALK = 0.216;
	/** Half the ice and half a player, corner to corner is no worse than this along an axis. */
	private static final double OUT_OF_REACH = 0.75 + 0.3;

	@Test
	void afterItStopsAWalkIsEnoughToGetAway() {
		IceFall ice = new IceFall();
		while (ice.stage() != Stage.LOCKS) {
			ice.tick();
		}
		// The lowest it ever hangs: the time from the stop to the head of a player, less a slow reaction.
		double drop = LiftPlan.LOWEST - 1.5 - 1.8;
		int ticks = 0;
		double fallen = 0;
		while (fallen < drop) {
			ice.tick();
			fallen += ice.speed();
			ticks++;
		}
		int reaction = 8;
		assertTrue((ticks - reaction) * WALK > OUT_OF_REACH, "only " + ticks + " ticks of warning");
	}

	@Test
	void whoKeepsWalkingIsNeverUnderIt() {
		assertTrue(IceFall.FOLLOWS_AT < WALK);
	}

	@Test
	void itRisesHangsStopsAndFalls() {
		IceFall ice = new IceFall();
		assertEquals(0, ice.risen());
		int ticks = 0;
		while (ice.stage() != Stage.FALLS) {
			assertTrue(ice.needsItsMaker());
			assertEquals(0, ice.speed());
			ice.tick();
			ticks++;
		}
		assertEquals(IceFall.TICKS_TO_RISE + IceFall.TICKS_TO_HANG + IceFall.TICKS_LOCKED, ticks);
		assertEquals(1, ice.risen());
	}

	@Test
	void iceThatFallsForeverBreaks() {
		IceFall ice = new IceFall();
		for (int i = 0; i < 200; i++) {
			ice.tick();
		}
		assertEquals(Stage.BROKEN, ice.stage());
	}

	@Test
	void aRoofKeepsItOff() {
		assertEquals(OptionalInt.empty(), LiftPlan.height(3));
		assertEquals(OptionalInt.of(LiftPlan.LOWEST), LiftPlan.height(LiftPlan.LOWEST));
		assertEquals(OptionalInt.of(LiftPlan.HIGHEST), LiftPlan.height(60));
	}
}
