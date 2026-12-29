package com.vailor.machina.domain.drive;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * What a player has built onto the four edges of a mill hub, and whether it can turn. It needs two arms opposite
 * each other or all four, cloth on each, and about the same weight on opposite arms. They need not
 * mirror each other.
 *
 * @param place the block at fault, or the hub if there is none
 * @param heavier blocks on the heavier of two uneven arms, else 0
 * @param lighter blocks on the lighter of two uneven arms, else 0
 * @param cells every block of the arms, none if the plan has a problem
 * @param reach how far out the furthest cloth is, in whole blocks
 */
public record ArmPlan(Problem problem, Cell place, int heavier, int lighter, Set<Cell> cells, int reach, int strength) {
	/** How far from the hub a block may be. */
	public static final int LONGEST = 12;
	/** Layers of blocks from the hub's own towards the front. Behind the hub is the house, so nothing there counts. */
	public static final int DEEPEST = 3;
	public static final int MOST = 300;
	/** What an arm can take from the wind for each block it reaches out, so breadth alone does not make a giant. */
	private static final double MOST_PER_REACH_AND_ARM = 1.25;
	/** Not much more than the biggest mill of sails, which is 32. */
	public static final int STRONGEST = 40;
	private static final Cell HUB = new Cell(0, 0, 0);

	/** A block's place: to the right for someone looking at the front of the mill, up, and out towards them. */
	public record Cell(int right, int up, int out) {
		private Cell plus(int right, int up, int out) {
			return new Cell(this.right + right, this.up + up, this.out + out);
		}

		/** Square of the distance from the axle. */
		private int swing() {
			return right * right + up * up;
		}

		private boolean fits() {
			return out >= 0 && out < DEEPEST && isWithin(swing(), LONGEST);
		}
	}

	/** What is in a place, as far as a mill cares. */
	public enum Stuff {
		FRAME, CLOTH,
		/** It could turn if it were not full of water. */
		WET,
		OTHER, UNSEEN;

		private boolean joins() {
			return this == FRAME || this == CLOTH || this == WET;
		}
	}

	public enum Problem {
		NONE, NO_ARMS, ONE_SIDED, NO_CLOTH, UNEVEN,
		/** The arms run on into something too far away to turn. */
		JOINED,
		TOO_MANY, WET, UNSEEN
	}

	private enum Arm {
		UP(0, 1), RIGHT(1, 0), DOWN(0, -1), LEFT(-1, 0);

		private final Cell root;

		Arm(int right, int up) {
			root = new Cell(right, up, 0);
		}

		private Arm opposite() {
			return values()[(ordinal() + 2) % 4];
		}

		/** Which of four arms a place belongs to. A quarter turn takes each arm exactly to the next. */
		private static Arm ofFour(Cell cell) {
			if (cell.up > 0 && -cell.up < cell.right && cell.right <= cell.up) {
				return UP;
			}
			if (cell.right > 0 && -cell.right <= cell.up && cell.up < cell.right) {
				return RIGHT;
			}
			return cell.up < 0 && cell.up <= cell.right && cell.right < -cell.up ? DOWN : LEFT;
		}

		/** Which of this arm and the one opposite a place belongs to. */
		private Arm ofTwo(Cell cell) {
			int along = cell.right * root.right + cell.up * root.up;
			int aside = cell.right * root.up - cell.up * root.right;
			return along > 0 || along == 0 && aside > 0 ? this : opposite();
		}
	}

	/** Follows the blocks from the four edges of the hub. */
	public static ArmPlan gather(Function<Cell, Stuff> look) {
		Map<Cell, Stuff> found = new LinkedHashMap<>();
		Deque<Cell> open = new ArrayDeque<>();
		List<Arm> arms = new ArrayList<>();
		for (Arm arm : Arm.values()) {
			Stuff stuff = look.apply(arm.root);
			if (stuff == Stuff.UNSEEN) {
				return bad(Problem.UNSEEN, arm.root);
			}
			if (stuff.joins()) {
				found.put(arm.root, stuff);
				open.add(arm.root);
				arms.add(arm);
			}
		}
		if (arms.isEmpty()) {
			return bad(Problem.NO_ARMS, HUB);
		}
		Set<Cell> seen = new HashSet<>(found.keySet());
		seen.add(HUB);
		while (!open.isEmpty()) {
			Cell cell = open.remove();
			if (found.get(cell) == Stuff.WET) {
				return bad(Problem.WET, cell);
			}
			for (Cell next : List.of(cell.plus(1, 0, 0), cell.plus(-1, 0, 0), cell.plus(0, 1, 0), cell.plus(0, -1, 0),
					cell.plus(0, 0, 1), cell.plus(0, 0, -1))) {
				if (next.out < 0 || !seen.add(next)) {
					continue;
				}
				Stuff stuff = look.apply(next);
				if (stuff == Stuff.UNSEEN) {
					return bad(Problem.UNSEEN, next);
				}
				if (!stuff.joins()) {
					continue;
				}
				if (!next.fits()) {
					return bad(Problem.JOINED, next);
				}
				if (found.size() == MOST) {
					return bad(Problem.TOO_MANY, next);
				}
				found.put(next, stuff);
				open.add(next);
			}
		}
		return judge(found, arms);
	}

	private static ArmPlan judge(Map<Cell, Stuff> found, List<Arm> arms) {
		for (Arm arm : arms) {
			if (!arms.contains(arm.opposite())) {
				return bad(Problem.ONE_SIDED, arm.opposite().root);
			}
		}
		Map<Arm, List<Cell>> blocks = new EnumMap<>(Arm.class);
		arms.forEach(arm -> blocks.put(arm, new ArrayList<>()));
		// What sits on the axle itself weighs on no arm.
		found.keySet().stream().filter(cell -> cell.swing() > 0)
				.forEach(cell -> blocks.get(arms.size() == 4 ? Arm.ofFour(cell) : arms.getFirst().ofTwo(cell)).add(cell));
		for (Arm arm : arms) {
			if (blocks.get(arm).stream().noneMatch(cell -> found.get(cell) == Stuff.CLOTH)) {
				return bad(Problem.NO_CLOTH, arm.root);
			}
		}
		for (Arm arm : arms) {
			int here = blocks.get(arm).size();
			int there = blocks.get(arm.opposite()).size();
			if (here - there > slack(here)) {
				return new ArmPlan(Problem.UNEVEN, furthest(blocks.get(arm)), here, there, Set.of(), 0, 0);
			}
		}
		// Cloth behind cloth catches nothing.
		Set<Cell> catching = new HashSet<>();
		found.forEach((cell, stuff) -> {
			if (stuff == Stuff.CLOTH) {
				catching.add(new Cell(cell.right, cell.up, 0));
			}
		});
		double strength = catching.stream().mapToDouble(cell -> pull(Math.sqrt(cell.swing()))).sum();
		int reach = (int) Math.round(Math.sqrt(furthest(catching).swing()));
		double most = Math.min(STRONGEST, reach * arms.size() * MOST_PER_REACH_AND_ARM);
		return new ArmPlan(Problem.NONE, HUB, 0, 0, Set.copyOf(found.keySet()), reach, (int) Math.max(1, Math.round(Math.min(most, strength))));
	}

	/** How many blocks two opposite arms may differ by: one, or a tenth of the heavier. */
	public static int slack(int heavier) {
		return Math.max(1, heavier / 10);
	}

	/** What one block of cloth gives this far out. A plain row of wool comes to about what a row of sails gives. */
	private static double pull(double distance) {
		return 0.7 + 0.075 * distance;
	}

	private static Cell furthest(Collection<Cell> cells) {
		return cells.stream().max((a, b) -> Integer.compare(a.swing(), b.swing())).orElse(HUB);
	}

	private static ArmPlan bad(Problem problem, Cell place) {
		return new ArmPlan(problem, place, 0, 0, Set.of(), 0, 0);
	}

	public boolean sound() {
		return problem == Problem.NONE;
	}

	/** Every place that turning blocks pass through, in each layer, without the blocks' own places and the hub's. */
	public static Set<Cell> swept(Set<Cell> cells) {
		Set<Cell> swept = new HashSet<>();
		for (int out = 0; out < DEEPEST; out++) {
			int layer = out;
			List<Cell> here = cells.stream().filter(cell -> cell.out == layer).toList();
			if (here.isEmpty()) {
				continue;
			}
			double reach = Math.sqrt(furthest(here).swing());
			for (int right = -LONGEST; right <= LONGEST; right++) {
				for (int up = -LONGEST; up <= LONGEST; up++) {
					Cell cell = new Cell(right, up, out);
					if (isWithin(cell.swing(), reach) && !cell.equals(HUB) && !cells.contains(cell)) {
						swept.add(cell);
					}
				}
			}
		}
		return swept;
	}

	/** Whether the middle of a block lies in a disc that reaches half a block past the middle of its last one. */
	private static boolean isWithin(int swing, double reach) {
		return swing <= (reach + 0.5) * (reach + 0.5);
	}
}
