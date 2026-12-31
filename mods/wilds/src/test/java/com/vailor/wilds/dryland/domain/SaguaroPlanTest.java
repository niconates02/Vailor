package com.vailor.wilds.dryland.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.dryland.domain.SaguaroPlan.Arm;
import com.vailor.wilds.dryland.domain.SaguaroPlan.Part;
import com.vailor.wilds.dryland.domain.SaguaroPlan.Piece;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SaguaroPlanTest {
	@Test
	void everyOneHasOneToThreeArmsOnSidesAndHeightsOfTheirOwn() {
		Set<Integer> counts = new HashSet<>();
		for (int seed = 0; seed < 500; seed++) {
			SaguaroPlan plan = SaguaroPlan.make(new Random(seed)::nextInt);
			counts.add(plan.arms().size());
			assertTrue(plan.height() >= SaguaroPlan.SHORTEST && plan.height() <= SaguaroPlan.TALLEST);
			assertEquals(plan.arms().size(), plan.arms().stream().map(Arm::at).distinct().count());
			assertEquals(plan.arms().size(), plan.arms().stream().map(Arm::side).distinct().count());
			for (Arm arm : plan.arms()) {
				assertTrue(arm.at() >= 1 && arm.length() >= 1, "an arm starts above the ground and turns up");
				assertTrue(arm.at() + arm.length() < plan.height(), "no arm is higher than the trunk");
			}
		}
		assertEquals(Set.of(1, 2, 3), counts);
	}

	@Test
	void everyPieceStandsOnOneThatGrewBefore() {
		for (int seed = 0; seed < 200; seed++) {
			Set<String> grown = new HashSet<>();
			for (Piece piece : SaguaroPlan.make(new Random(seed)::nextInt).pieces()) {
				boolean held = piece.y() == 0 && piece.part() == Part.TRUNK || (piece.part() == Part.ELBOW
						? grown.contains("0 " + piece.y() + " 0") : grown.contains(piece.x() + " " + (piece.y() - 1) + " " + piece.z()));
				assertTrue(held, "seed " + seed + ": " + piece);
				assertTrue(grown.add(piece.x() + " " + piece.y() + " " + piece.z()), "two pieces in one place");
			}
		}
	}
}
