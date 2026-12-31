package com.vailor.wilds.dryland.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.dryland.domain.Skeleton.Beast;
import com.vailor.wilds.dryland.domain.Skeleton.Bone;
import com.vailor.wilds.dryland.domain.Skeleton.Place;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SkeletonTest {
	private static Set<Place> places(Skeleton skeleton) {
		return skeleton.bones().stream().map(Bone::place).collect(Collectors.toSet());
	}

	@ParameterizedTest
	@EnumSource(Beast.class)
	void itKeepsToItsPlotAndIsLarge(Beast beast) {
		for (int seed = 0; seed < 100; seed++) {
			Skeleton skeleton = Skeleton.of(beast, new Random(seed)::nextInt);
			assertTrue(skeleton.bones().size() >= 70 && skeleton.bones().size() <= 220, skeleton.bones().size() + " bones");
			for (Place place : places(skeleton)) {
				assertTrue(Math.abs(place.along()) <= Skeleton.REACH && Math.abs(place.across()) <= Skeleton.HALF_WIDTH
						&& place.height() >= 0 && place.height() <= Skeleton.TALLEST, beast + " " + place);
			}
		}
	}

	@ParameterizedTest
	@EnumSource(Beast.class)
	void noBoneHangsInTheAir(Beast beast) {
		for (int seed = 0; seed < 100; seed++) {
			Set<Place> bones = places(Skeleton.of(beast, new Random(seed)::nextInt));
			Set<Place> held = bones.stream().filter(p -> p.height() <= 1).collect(Collectors.toCollection(HashSet::new));
			ArrayDeque<Place> open = new ArrayDeque<>(held);
			while (!open.isEmpty()) {
				Place from = open.poll();
				for (Place to : bones) {
					int away = Math.abs(to.along() - from.along()) + Math.abs(to.across() - from.across()) + Math.abs(to.height() - from.height());
					if (away == 1 && held.add(to)) {
						open.add(to);
					}
				}
			}
			assertEquals(bones.size(), held.size(), beast + " with seed " + seed);
		}
	}

	@ParameterizedTest
	@EnumSource(Beast.class)
	void itLooksAtYouFromBothSides(Beast beast) {
		Skeleton skeleton = Skeleton.of(beast, new Random(3)::nextInt);
		assertTrue(skeleton.eyes().size() >= 2);
		assertTrue(skeleton.eyes().stream().noneMatch(places(skeleton)::contains), "an eye is filled with bone");
	}
}
