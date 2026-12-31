package com.vailor.wilds.reef.domain;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;

/** The outline of a tide pool: a small, uneven hollow, two blocks deep at most, with a rim all around. */
public record PoolShape(List<Cell> water, List<Cell> rim) {
	/** Furthest that water or rim lies from the middle, along either axis. */
	public static final int REACH = 4;

	/** A column of the pool, counted from its middle. The depth of the rim is zero. */
	public record Cell(int x, int z, int depth) {
	}

	private record Spot(int x, int z) {
	}

	/** @param below gives a random number from zero up to, but not including, its argument */
	public static PoolShape make(IntUnaryOperator below) {
		double wide = 1.5 + below.applyAsInt(16) / 10.0;
		double deep = 1.5 + below.applyAsInt(11) / 10.0;
		boolean turned = below.applyAsInt(2) == 0;
		double alongX = turned ? deep : wide;
		double alongZ = turned ? wide : deep;

		List<Cell> water = new ArrayList<>();
		Set<Spot> wet = new LinkedHashSet<>();
		for (int x = 1 - REACH; x < REACH; x++) {
			for (int z = 1 - REACH; z < REACH; z++) {
				double out = Math.sqrt(x * x / (alongX * alongX) + z * z / (alongZ * alongZ));
				boolean ragged = out > 0.8 && below.applyAsInt(4) == 0;
				if (out <= 1.05 && !ragged) {
					water.add(new Cell(x, z, out < 0.5 ? 2 : 1));
					wet.add(new Spot(x, z));
				}
			}
		}
		return ringed(water, wet);
	}

	/** A hollow the sea has washed out of sand: rounded lobes run together, shallow, and deeper in one or two places. */
	public static PoolShape washedOut(IntUnaryOperator below) {
		boolean turned = below.applyAsInt(2) == 0;
		double slant = (below.applyAsInt(21) - 10) / 10.0;
		double first = 1.5 + below.applyAsInt(7) / 10.0;
		double second = 1.1 + below.applyAsInt(6) / 10.0;
		double third = 0.9 + below.applyAsInt(4) / 10.0;
		int side = below.applyAsInt(2) == 0 ? 1 : -1;

		List<Cell> water = new ArrayList<>();
		Set<Spot> wet = new LinkedHashSet<>();
		for (int x = 1 - REACH; x < REACH; x++) {
			for (int z = 1 - REACH; z < REACH; z++) {
				double u = turned ? z : x;
				double v = turned ? x : z;
				double middle = Math.hypot(u + 1, v) / first;
				boolean in = middle <= 1 || Math.hypot(u - 1.3, v - slant) <= second || Math.hypot(u, v - 1.8 * side) <= third;
				if (in) {
					water.add(new Cell(x, z, middle < 0.65 ? 2 : 1));
					wet.add(new Spot(x, z));
				}
			}
		}
		return ringed(water, wet);
	}

	private static PoolShape ringed(List<Cell> water, Set<Spot> wet) {
		Set<Spot> around = new LinkedHashSet<>();
		for (Spot spot : wet) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					Spot beside = new Spot(spot.x() + dx, spot.z() + dz);
					if (!wet.contains(beside)) {
						around.add(beside);
					}
				}
			}
		}
		return new PoolShape(List.copyOf(water), around.stream().map(s -> new Cell(s.x(), s.z(), 0)).toList());
	}
}
