package com.vailor.wilds.dryland.domain;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.dryland.domain.OasisShape.Shore;
import com.vailor.wilds.dryland.domain.OasisShape.Water;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class OasisShapeTest {
	private record Spot(int x, int z) {
	}

	private static List<OasisShape> many() {
		return new Random(1).ints(300).mapToObj(seed -> OasisShape.make(new Random(seed)::nextInt)).toList();
	}

	@Test
	void thePoolIsSixToTwelveBlocksWideAndInOnePiece() {
		for (OasisShape shape : many()) {
			Set<Spot> wet = shape.water().stream().map(w -> new Spot(w.x(), w.z())).collect(Collectors.toSet());
			int wide = 1 + wet.stream().mapToInt(Spot::x).max().orElseThrow() - wet.stream().mapToInt(Spot::x).min().orElseThrow();
			int deep = 1 + wet.stream().mapToInt(Spot::z).max().orElseThrow() - wet.stream().mapToInt(Spot::z).min().orElseThrow();
			assertTrue(Math.min(wide, deep) >= 6 && Math.max(wide, deep) <= 12, wide + " by " + deep);
			assertTrue(wet.size() < wide * deep * 0.92, "a rectangle of " + wide + " by " + deep);
			Set<Spot> reached = new HashSet<>(Set.of(wet.iterator().next()));
			for (int before = 0; before < reached.size();) {
				before = reached.size();
				for (Spot spot : List.copyOf(reached)) {
					for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
						Spot next = new Spot(spot.x() + step[0], spot.z() + step[1]);
						if (wet.contains(next)) {
							reached.add(next);
						}
					}
				}
			}
			assertTrue(reached.size() == wet.size(), "two pools");
		}
	}

	@Test
	void everyShoreIsKnownAndNothingReachesTooFar() {
		for (OasisShape shape : many()) {
			Set<Spot> known = shape.water().stream().map(w -> new Spot(w.x(), w.z())).collect(Collectors.toSet());
			known.addAll(shape.shore().stream().map(s -> new Spot(s.x(), s.z())).toList());
			for (Water water : shape.water()) {
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = -1; dz <= 1; dz++) {
						assertTrue(known.contains(new Spot(water.x() + dx, water.z() + dz)), "open water at the edge");
					}
				}
			}
			assertTrue(known.stream().allMatch(s -> Math.max(Math.abs(s.x()), Math.abs(s.z())) <= OasisShape.REACH));
			assertTrue(shape.water().stream().anyMatch(w -> w.depth() > 1), "nowhere deep");
			assertTrue(shape.shore().stream().filter(Shore::isGreen).count() > 20, "hardly any green");
			assertTrue(shape.shore().stream().filter(Shore::isBank).allMatch(Shore::isGreen), "bare sand at the water");
			assertTrue(shape.shore().stream().filter(s -> s.away() <= 1.5).allMatch(Shore::isGreen), "the rim is too narrow");
		}
	}
}
