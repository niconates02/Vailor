package com.vailor.refrain.gametest;

import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

/** Dice whose first throws are known. */
final class Dice implements RandomGenerator {
	private final RandomGenerator rest = new SplittableRandom(11);
	private final double[] first;
	int thrown;

	Dice(double... first) {
		this.first = first;
	}

	@Override
	public double nextDouble() {
		return thrown++ < first.length ? first[thrown - 1] : rest.nextDouble();
	}

	@Override
	public long nextLong() {
		return rest.nextLong();
	}
}
