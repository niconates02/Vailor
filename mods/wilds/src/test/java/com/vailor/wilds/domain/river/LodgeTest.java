package com.vailor.wilds.domain.river;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LodgeTest {
	private static int build(Map<Lodge.Cell, Integer> built, Map<Lodge.Cell, Integer> blocked) {
		int loads = 0;
		Optional<Lodge.Cell> next;
		while ((next = Lodge.next(cell -> blocked.getOrDefault(cell, built.getOrDefault(cell, 0)))).isPresent()) {
			Lodge.Cell cell = next.get();
			built.merge(cell, Lodge.A_LOAD, (a, b) -> Math.min(cell.layers(), a + b));
			built.computeIfPresent(cell, (key, layers) -> Math.min(cell.layers(), layers));
			assertTrue(++loads < 100, "never finished");
		}
		return loads;
	}

	@Test
	void aFamilyFinishesInAboutTwentyLoads() {
		Map<Lodge.Cell, Integer> built = new HashMap<>();
		int loads = build(built, Map.of());
		assertTrue(loads >= 15 && loads <= 25, loads + " loads");
		Lodge.PLAN.forEach(cell -> assertEquals(cell.layers(), built.get(cell)));
	}

	@Test
	void nothingIsBuiltInTheAir() {
		for (Lodge.Cell cell : Lodge.PLAN) {
			if (cell.y() > 0) {
				assertTrue(Lodge.PLAN.stream().anyMatch(below -> below.x() == cell.x() && below.z() == cell.z() && below.y() == cell.y() - 1
						&& below.layers() == Lodge.FULL && Lodge.PLAN.indexOf(below) < Lodge.PLAN.indexOf(cell)));
			}
		}
	}

	@Test
	void blockedPlacesAreLeftOut() {
		Map<Lodge.Cell, Integer> built = new HashMap<>();
		build(built, Map.of(Lodge.PLAN.get(1), Lodge.BLOCKED));
		assertEquals(Lodge.PLAN.size() - 1, built.size());
	}
}
