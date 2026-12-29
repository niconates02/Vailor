package com.vailor.wilds.domain.pets;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Finds a way over floors, walls and ceilings. A {@link Foothold} is one side of the air in a block:
 * the air at x, y, z, clinging to the solid block in the direction of its side.
 */
public final class Walls {
	/** The world, as far as clinging goes. */
	public interface Blocks {
		/** Air an animal fits in. */
		boolean isOpen(int x, int y, int z);

		/** Whether the block at x, y, z has a firm face towards the open block on its other side. */
		boolean isFirm(int x, int y, int z, Side towards);
	}

	/** Which way the block it clings to lies. */
	public enum Side {
		DOWN(0, -1, 0), UP(0, 1, 0), NORTH(0, 0, -1), SOUTH(0, 0, 1), WEST(-1, 0, 0), EAST(1, 0, 0);

		public final int x;
		public final int y;
		public final int z;

		Side(int x, int y, int z) {
			this.x = x;
			this.y = y;
			this.z = z;
		}

		public Side opposite() {
			return values()[ordinal() ^ 1];
		}
	}

	public record Foothold(int x, int y, int z, Side side) {
		boolean exists(Blocks blocks) {
			return blocks.isOpen(x, y, z) && blocks.isFirm(x + side.x, y + side.y, z + side.z, side.opposite());
		}
	}

	private Walls() {
	}

	/** Straight on, round an inner corner, and round an outer one. */
	static List<Foothold> next(Foothold from, Blocks blocks) {
		List<Foothold> result = new ArrayList<>();
		for (Side way : Side.values()) {
			if (way == from.side || way == from.side.opposite()) {
				continue;
			}
			Foothold corner = new Foothold(from.x, from.y, from.z, way);
			Foothold straight = new Foothold(from.x + way.x, from.y + way.y, from.z + way.z, from.side);
			if (corner.exists(blocks)) {
				result.add(corner);
			} else if (straight.exists(blocks)) {
				result.add(straight);
			} else if (blocks.isOpen(straight.x, straight.y, straight.z)) {
				Foothold around = new Foothold(straight.x + from.side.x, straight.y + from.side.y, straight.z + from.side.z, way.opposite());
				if (around.exists(blocks)) {
					result.add(around);
				}
			}
		}
		return result;
	}

	/**
	 * The shortest way to the first foothold that will do, without the start. Empty if there is none
	 * within so many steps of looking.
	 */
	public static List<Foothold> way(Foothold from, Predicate<Foothold> wanted, Blocks blocks, int looks) {
		Map<Foothold, Foothold> cameFrom = new HashMap<>();
		ArrayDeque<Foothold> open = new ArrayDeque<>();
		cameFrom.put(from, from);
		open.add(from);
		while (!open.isEmpty() && looks-- > 0) {
			Foothold at = open.poll();
			if (wanted.test(at) && at != from) {
				List<Foothold> way = new ArrayList<>();
				for (Foothold step = at; step != from; step = cameFrom.get(step)) {
					way.add(step);
				}
				Collections.reverse(way);
				return way;
			}
			for (Foothold step : next(at, blocks)) {
				if (cameFrom.putIfAbsent(step, at) == null) {
					open.add(step);
				}
			}
		}
		return List.of();
	}
}
