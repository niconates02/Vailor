package com.vailor.wilds.reef.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PoolShapeTest {
	@Test
	void waterIsAlwaysRingedByItsRim() {
		for (int seed = 0; seed < 500; seed++) {
			isRinged(PoolShape.make(new Random(seed)::nextInt), seed);
			isRinged(PoolShape.washedOut(new Random(seed)::nextInt), seed);
		}
	}

	private static void isRinged(PoolShape pool, int seed) {
		Set<Long> wet = new HashSet<>();
		Set<Long> rim = new HashSet<>();
		pool.water().forEach(c -> wet.add(key(c.x(), c.z())));
		pool.rim().forEach(c -> rim.add(key(c.x(), c.z())));
		assertTrue(wet.size() >= 5, "a puddle of " + wet.size() + " with seed " + seed);
		for (PoolShape.Cell cell : pool.water()) {
			assertTrue(cell.depth() == 1 || cell.depth() == 2);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					long beside = key(cell.x() + dx, cell.z() + dz);
					assertTrue(wet.contains(beside) != rim.contains(beside), "leak with seed " + seed);
				}
			}
		}
		for (PoolShape.Cell cell : pool.rim()) {
			assertEquals(0, cell.depth());
			assertTrue(Math.max(Math.abs(cell.x()), Math.abs(cell.z())) <= PoolShape.REACH);
		}
	}

	private static long key(int x, int z) {
		return x * 1000L + z;
	}
}
