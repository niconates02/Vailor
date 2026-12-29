package com.vailor.dread.domain;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Finds ways for something that goes over floors, walls and ceilings alike, from one cell to the next
 * through any of its six sides. Never looks at more than {@code budget} cells.
 */
public final class Crawl {
	private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};

	/** What the cells are like. */
	public interface Rock {
		/** Whether it can go from a cell to the one beside it: there is room, something to hold on to, and nothing that stops it. */
		boolean canStep(Cell from, Cell to);

		/** How little it likes a cell. 1 is the least there is. */
		double cost(Cell cell);
	}

	private record Step(Cell cell, double spent, double expected) {
	}

	private Crawl() {
	}

	/**
	 * The way to the first cell that will do, the start included. Empty if none was found.
	 *
	 * @param farness at most how much it still costs from a cell, 0 where nothing is known
	 */
	public static List<Cell> to(Cell start, Rock rock, Predicate<Cell> willDo, ToDoubleFunction<Cell> farness, int budget) {
		Map<Cell, Cell> cameFrom = new HashMap<>();
		Cell[] found = new Cell[1];
		explore(start, rock, farness, budget, cameFrom, cell -> {
			found[0] = willDo.test(cell) ? cell : null;
			return found[0] != null;
		});
		return found[0] == null ? List.of() : trace(cameFrom, found[0]);
	}

	/** The way to the best of all the cells near enough to be looked at. */
	public static List<Cell> toBest(Cell start, Rock rock, ToDoubleFunction<Cell> worth, int budget) {
		Map<Cell, Cell> cameFrom = new HashMap<>();
		Cell[] best = {start};
		double[] most = {worth.applyAsDouble(start)};
		explore(start, rock, cell -> 0, budget, cameFrom, cell -> {
			double value = worth.applyAsDouble(cell);
			if (value > most[0]) {
				most[0] = value;
				best[0] = cell;
			}
			return false;
		});
		return trace(cameFrom, best[0]);
	}

	private static void explore(Cell start, Rock rock, ToDoubleFunction<Cell> farness, int budget, Map<Cell, Cell> cameFrom, Predicate<Cell> stopAt) {
		Map<Cell, Double> spent = new HashMap<>();
		PriorityQueue<Step> open = new PriorityQueue<>(Comparator.comparingDouble(Step::expected));
		open.add(new Step(start, 0, farness.applyAsDouble(start)));
		spent.put(start, 0.0);
		int looked = 0;
		while (!open.isEmpty() && looked < budget) {
			Step step = open.poll();
			if (step.spent() > spent.get(step.cell())) {
				continue;
			}
			looked++;
			if (stopAt.test(step.cell())) {
				return;
			}
			for (int[] side : SIDES) {
				Cell next = new Cell(step.cell().x() + side[0], step.cell().y() + side[1], step.cell().z() + side[2]);
				double total = step.spent() + 1;
				if (total >= spent.getOrDefault(next, Double.MAX_VALUE) || !rock.canStep(step.cell(), next)) {
					continue;
				}
				total = step.spent() + rock.cost(next);
				if (total < spent.getOrDefault(next, Double.MAX_VALUE)) {
					spent.put(next, total);
					cameFrom.put(next, step.cell());
					open.add(new Step(next, total, total + farness.applyAsDouble(next)));
				}
			}
		}
	}

	private static List<Cell> trace(Map<Cell, Cell> cameFrom, Cell end) {
		Deque<Cell> way = new ArrayDeque<>();
		for (Cell cell = end; cell != null; cell = cameFrom.get(cell)) {
			way.addFirst(cell);
		}
		return List.copyOf(way);
	}
}
