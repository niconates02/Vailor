package com.vailor.machina.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.machina.domain.drive.ArmPlan;
import com.vailor.machina.domain.drive.ArmPlan.Cell;
import com.vailor.machina.domain.drive.ArmPlan.Problem;
import com.vailor.machina.domain.drive.ArmPlan.Stuff;
import com.vailor.machina.domain.drive.SailPlan;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ArmPlanTest {
	private final Map<Cell, Stuff> world = new HashMap<>();

	private ArmPlan gather() {
		return ArmPlan.gather(cell -> world.getOrDefault(cell, Stuff.OTHER));
	}

	private void put(int right, int up, int out, Stuff stuff) {
		world.put(new Cell(right, up, out), stuff);
	}

	/** Plain rows of wool, up, right, down and left. */
	private void rows(int up, int right, int down, int left) {
		for (int i = 1; i <= Math.max(Math.max(up, down), Math.max(left, right)); i++) {
			if (i <= up) {
				put(0, i, 0, Stuff.CLOTH);
			}
			if (i <= right) {
				put(i, 0, 0, Stuff.CLOTH);
			}
			if (i <= down) {
				put(0, -i, 0, Stuff.CLOTH);
			}
			if (i <= left) {
				put(-i, 0, 0, Stuff.CLOTH);
			}
		}
	}

	private ArmPlan ofRows(int up, int right, int down, int left) {
		world.clear();
		rows(up, right, down, left);
		return gather();
	}

	@Test
	void plainRowsOfWoolAreEnough() {
		assertEquals(20, ofRows(5, 5, 5, 5).cells().size());
		assertTrue(ofRows(3, 0, 3, 0).sound());
		assertTrue(ofRows(0, 12, 0, 12).sound());
		assertEquals(12, ofRows(0, 12, 0, 12).reach());
		assertTrue(ofRows(5, 3, 5, 3).sound(), "only opposite arms are compared");
	}

	@Test
	void armsComeInPairs() {
		assertEquals(Problem.NO_ARMS, gather().problem());
		assertEquals(Problem.ONE_SIDED, ofRows(3, 0, 0, 0).problem());
		assertEquals(new Cell(0, -1, 0), ofRows(3, 0, 0, 0).place());
		assertEquals(Problem.ONE_SIDED, ofRows(3, 3, 0, 0).problem());
		assertEquals(new Cell(-1, 0, 0), ofRows(3, 3, 3, 0).place());
	}

	@Test
	void everyArmNeedsCloth() {
		rows(3, 3, 3, 3);
		for (int i = 1; i <= 3; i++) {
			put(i, 0, 0, Stuff.FRAME);
		}
		assertEquals(Problem.NO_CLOTH, gather().problem());
		assertEquals(new Cell(1, 0, 0), gather().place());
		put(2, 1, 0, Stuff.CLOTH);
		assertTrue(gather().sound(), "one more block, and it is cloth");
	}

	@Test
	void oppositeArmsWeighAboutTheSame() {
		assertTrue(ofRows(4, 0, 3, 0).sound());
		ArmPlan uneven = ofRows(3, 0, 5, 0);
		assertEquals(Problem.UNEVEN, uneven.problem());
		assertEquals(new Cell(0, -5, 0), uneven.place(), "the end of the heavier arm");
		assertEquals(5, uneven.heavier());
		assertEquals(3, uneven.lighter());
		assertEquals(1, ArmPlan.slack(19));
		assertEquals(2, ArmPlan.slack(20));
	}

	@Test
	void armsNeedNotMirrorEachOther() {
		rows(4, 0, 4, 0);
		put(1, 3, 0, Stuff.CLOTH);
		put(1, 4, 0, Stuff.CLOTH);
		put(-1, -2, 0, Stuff.FRAME);
		put(0, -2, 1, Stuff.FRAME);
		assertTrue(gather().sound());
	}

	/** The same shape turned by a quarter must be judged the same, wide blades and joined corners too. */
	@Test
	void aQuarterTurnChangesNothing() {
		for (int right = -1; right <= 2; right++) {
			for (int up = 1; up <= 5; up++) {
				for (Cell c : new Cell[] {new Cell(right, up, 0), new Cell(up, -right, 0), new Cell(-right, -up, 0), new Cell(-up, right, 0)}) {
					world.put(c, Stuff.CLOTH);
				}
			}
		}
		world.remove(new Cell(0, 0, 0));
		assertTrue(gather().sound());
		put(6, 0, 0, Stuff.FRAME);
		put(6, 1, 0, Stuff.FRAME);
		put(6, 2, 0, Stuff.FRAME);
		put(6, 3, 0, Stuff.FRAME);
		assertEquals(Problem.UNEVEN, gather().problem());
		Map<Cell, Stuff> turned = world.entrySet().stream()
				.collect(Collectors.toMap(e -> new Cell(e.getKey().up(), -e.getKey().right(), e.getKey().out()), Map.Entry::getValue));
		ArmPlan before = gather();
		world.clear();
		world.putAll(turned);
		assertEquals(before.heavier(), gather().heavier());
		assertEquals(before.lighter(), gather().lighter());
	}

	@Test
	void twoBroadArmsShareTheirBlocksEvenly() {
		for (int right = -3; right <= 3; right++) {
			for (int up = 1; up <= 2; up++) {
				put(right, up, 0, Stuff.CLOTH);
				put(right, -up, 0, Stuff.CLOTH);
			}
		}
		assertTrue(gather().sound());
	}

	@Test
	void whatSitsOnTheAxleWeighsOnNoArm() {
		rows(1, 1, 1, 1);
		put(0, 1, 1, Stuff.FRAME);
		put(0, -1, 1, Stuff.FRAME);
		put(0, 0, 1, Stuff.FRAME);
		put(0, 0, 2, Stuff.FRAME);
		assertTrue(gather().sound());
		assertEquals(8, gather().cells().size());
	}

	@Test
	void whatRunsOnPastTheLimitsIsSomethingElse() {
		assertTrue(ofRows(12, 0, 12, 0).sound());
		assertEquals(Problem.JOINED, ofRows(13, 0, 13, 0).problem());
		rows(3, 3, 3, 3);
		for (int out = 1; out < ArmPlan.DEEPEST; out++) {
			put(0, 2, out, Stuff.FRAME);
			put(0, -2, out, Stuff.FRAME);
		}
		world.keySet().removeIf(cell -> Math.abs(cell.up()) > 3);
		assertTrue(gather().sound());
		put(0, 2, ArmPlan.DEEPEST, Stuff.FRAME);
		assertEquals(Problem.JOINED, gather().problem());
		assertEquals(new Cell(0, 2, ArmPlan.DEEPEST), gather().place());
	}

	/** The wall that the shaft comes out of touches the back of every arm. */
	@Test
	void nothingBehindTheHubIsEvenLookedAt() {
		rows(3, 3, 3, 3);
		ArmPlan plan = ArmPlan.gather(cell -> {
			assertTrue(cell.out() >= 0, "looked behind");
			return world.getOrDefault(cell, Stuff.OTHER);
		});
		assertTrue(plan.sound());
	}

	@Test
	void thereIsAMostABlocksCount() {
		for (int right = -9; right <= 9; right++) {
			for (int up = -9; up <= 9; up++) {
				if (right != 0 || up != 0) {
					put(right, up, 0, Stuff.CLOTH);
				}
			}
		}
		assertEquals(Problem.TOO_MANY, gather().problem());
		world.keySet().removeIf(cell -> Math.max(Math.abs(cell.right()), Math.abs(cell.up())) > 8);
		assertEquals(17 * 17 - 1, gather().cells().size());
	}

	@Test
	void waterAndWhatIsOutOfSightAreRefused() {
		rows(3, 3, 3, 3);
		put(0, 3, 0, Stuff.WET);
		assertEquals(Problem.WET, gather().problem());
		assertEquals(new Cell(0, 3, 0), gather().place());
		put(0, 3, 0, Stuff.UNSEEN);
		assertEquals(Problem.UNSEEN, gather().problem());
	}

	/** Neither wool nor sails make the other pointless. */
	@Test
	void woolIsAboutAsStrongAsSails() {
		for (int length = SailPlan.SHORTEST; length <= SailPlan.LONGEST; length++) {
			double sails = SailPlan.of(length, length, length, length).strength();
			assertEquals(sails, ofRows(length, length, length, length).strength(), 2, "four arms of " + length);
			assertEquals(sails / 2, ofRows(length, 0, length, 0).strength(), 1, "two arms of " + length);
		}
	}

	@Test
	void clothFurtherOutPullsMoreUpToACap() {
		rows(6, 6, 6, 6);
		world.replaceAll((cell, stuff) -> Stuff.FRAME);
		Map<Cell, Stuff> frame = Map.copyOf(world);
		int[] strength = new int[2];
		for (int i = 0; i < 2; i++) {
			world.putAll(frame);
			int far = i == 0 ? 1 : 5;
			for (int at = far; at <= far + 1; at++) {
				put(0, at, 0, Stuff.CLOTH);
				put(0, -at, 0, Stuff.CLOTH);
				put(at, 0, 0, Stuff.CLOTH);
				put(-at, 0, 0, Stuff.CLOTH);
			}
			strength[i] = gather().strength();
		}
		assertTrue(strength[1] > strength[0]);
		assertEquals(ArmPlan.STRONGEST, ofRows(12, 12, 12, 12).strength());
		assertTrue(ofRows(1, 1, 1, 1).strength() > 0);
	}

	@Test
	void clothBehindClothCatchesNothing() {
		int flat = ofRows(3, 3, 3, 3).strength();
		Set.copyOf(world.keySet()).forEach(cell -> put(cell.right(), cell.up(), 1, Stuff.CLOTH));
		assertEquals(24, gather().cells().size());
		assertEquals(flat, gather().strength());
	}

	@Test
	void eachLayerNeedsItsOwnDisc() {
		rows(3, 3, 3, 3);
		put(0, 1, 1, Stuff.FRAME);
		put(0, -1, 1, Stuff.FRAME);
		Set<Cell> swept = ArmPlan.swept(gather().cells());
		assertTrue(swept.contains(new Cell(2, 2, 0)) && swept.contains(new Cell(1, 1, 1)) && swept.contains(new Cell(0, 0, 1)));
		assertFalse(swept.contains(new Cell(3, 3, 0)) || swept.contains(new Cell(2, 0, 1)) || swept.contains(new Cell(0, 0, 0)));
		assertFalse(swept.contains(new Cell(0, 2, 0)), "its own place");
		assertTrue(swept.stream().noneMatch(cell -> cell.out() > 1));
	}
}
