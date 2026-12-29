package com.vailor.machina.domain.drive;

import java.util.Comparator;

/** The place of one part, in whole blocks. The order makes every calculation start at the same part. */
public record Spot(int x, int y, int z) implements Comparable<Spot> {
	private static final Comparator<Spot> ORDER =
			Comparator.comparingInt(Spot::x).thenComparingInt(Spot::y).thenComparingInt(Spot::z);

	public Spot towards(Side side) {
		return towards(side, 1);
	}

	public Spot towards(Side side, int blocks) {
		int by = side.sign() * blocks;
		return switch (side.axis()) {
			case X -> new Spot(x + by, y, z);
			case Y -> new Spot(x, y + by, z);
			case Z -> new Spot(x, y, z + by);
		};
	}

	@Override
	public int compareTo(Spot other) {
		return ORDER.compare(this, other);
	}
}
