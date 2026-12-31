package com.vailor.wilds.dryland.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/** The outline of an oasis: a pool of rounded bays run together, deepest in the middle, and the green around it. */
public record OasisShape(List<Water> water, List<Shore> shore) {
	public static final int NARROWEST = 6;
	public static final int WIDEST = 12;
	/** Furthest that anything lies from the middle, along either axis. */
	public static final int REACH = 11;
	private static final int DEEPEST = 3;
	private static final int WATER_REACH = 6;
	private static final double GREEN_LEAST = 2.3;
	private static final double GREEN_MOST = 4;

	/** A column of the pool, counted from the middle. */
	public record Water(int x, int z, int depth) {
	}

	/** What the ground beside the water is like. Thin ground lies between the green and the sand. */
	public enum Growth {
		GREEN, THIN, SAND
	}

	/** @param away distance to the water, from 1 for the bank itself */
	public record Shore(int x, int z, double away, Growth growth) {
		public boolean isGreen() {
			return growth == Growth.GREEN;
		}

		public boolean isBank() {
			return away < 1.5;
		}
	}

	private record Spot(int x, int z) {
	}

	/** @param below gives a random number from zero up to, but not including, its argument */
	public static OasisShape make(IntUnaryOperator below) {
		while (true) {
			Map<Spot, Integer> pool = pool(below);
			if (fits(pool)) {
				List<Water> water = pool.entrySet().stream()
						.map(cell -> new Water(cell.getKey().x(), cell.getKey().z(), cell.getValue())).toList();
				return new OasisShape(water, shore(pool, below));
			}
		}
	}

	private static double tenths(IntUnaryOperator below, int least, int most) {
		return (least + below.applyAsInt(most - least + 1)) / 10.0;
	}

	private static Map<Spot, Integer> pool(IntUnaryOperator below) {
		boolean turned = below.applyAsInt(2) == 0;
		int way = below.applyAsInt(2) == 0 ? 1 : -1;
		double main = tenths(below, 28, 38);
		double second = tenths(below, 20, 32);
		double slant = tenths(below, -18, 18);
		double third = tenths(below, 14, 23);
		double bay = tenths(below, -15, 10);
		int side = below.applyAsInt(2) == 0 ? 1 : -1;
		Map<Spot, Integer> wet = new LinkedHashMap<>();
		for (int x = -WATER_REACH; x <= WATER_REACH; x++) {
			for (int z = -WATER_REACH; z <= WATER_REACH; z++) {
				double u = (turned ? z : x) * way;
				double v = turned ? x : z;
				if (Math.hypot(u + 1.5, v) <= main || Math.hypot(u - 2.2, v - slant) <= second || Math.hypot(u - bay, v - 2.6 * side) <= third) {
					wet.put(new Spot(x, z), 1);
				}
			}
		}
		// No single blocks of water sticking out.
		wet.keySet().removeIf(spot -> beside(wet, spot) < 2);
		for (int depth = 2; depth <= DEEPEST; depth++) {
			int above = depth - 1;
			List<Spot> deeper = wet.keySet().stream().filter(spot -> isInside(wet, spot, above)).toList();
			int now = depth;
			deeper.forEach(spot -> wet.put(spot, now));
		}
		return wet;
	}

	private static List<Spot> sides(Spot spot) {
		return List.of(new Spot(spot.x() + 1, spot.z()), new Spot(spot.x() - 1, spot.z()),
				new Spot(spot.x(), spot.z() + 1), new Spot(spot.x(), spot.z() - 1));
	}

	private static long beside(Map<Spot, Integer> wet, Spot spot) {
		return sides(spot).stream().filter(wet::containsKey).count();
	}

	private static boolean isInside(Map<Spot, Integer> wet, Spot spot, int depth) {
		return sides(spot).stream().allMatch(side -> wet.getOrDefault(side, 0) >= depth);
	}

	private static boolean fits(Map<Spot, Integer> wet) {
		if (wet.isEmpty()) {
			return false;
		}
		int wide = 1 + wet.keySet().stream().mapToInt(Spot::x).max().orElse(0) - wet.keySet().stream().mapToInt(Spot::x).min().orElse(0);
		int deep = 1 + wet.keySet().stream().mapToInt(Spot::z).max().orElse(0) - wet.keySet().stream().mapToInt(Spot::z).min().orElse(0);
		return Math.min(wide, deep) >= NARROWEST && Math.max(wide, deep) <= WIDEST;
	}

	private static List<Shore> shore(Map<Spot, Integer> wet, IntUnaryOperator below) {
		double first = tenths(below, 0, 62);
		double second = tenths(below, 0, 62);
		List<Shore> shore = new ArrayList<>();
		for (int x = -REACH; x <= REACH; x++) {
			for (int z = -REACH; z <= REACH; z++) {
				Spot spot = new Spot(x, z);
				if (wet.containsKey(spot)) {
					continue;
				}
				double away = Double.MAX_VALUE;
				for (Spot water : wet.keySet()) {
					away = Math.min(away, Math.hypot(water.x() - x, water.z() - z));
				}
				// The green runs further out on some sides than on others, but reaches the water everywhere.
				double angle = Math.atan2(z, x);
				double green = Math.clamp(3.2 + 0.7 * Math.sin(2 * angle + first) + 0.6 * Math.sin(3 * angle + second), GREEN_LEAST, GREEN_MOST);
				if (away > green + 1) {
					continue;
				}
				int luck = below.applyAsInt(4);
				Growth growth = away <= green - 0.8 || away < 1.5 ? Growth.GREEN
						: away <= green ? luck == 0 ? Growth.THIN : Growth.GREEN
						: luck < 2 ? Growth.THIN : Growth.SAND;
				shore.add(new Shore(x, z, away, growth));
			}
		}
		return List.copyOf(shore);
	}
}
