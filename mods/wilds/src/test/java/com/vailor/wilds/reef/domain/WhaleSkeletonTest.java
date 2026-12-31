package com.vailor.wilds.reef.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.reef.domain.WhaleSkeleton.Bone;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WhaleSkeletonTest {
	/** Bones hold each other by a side or an edge. Every one must lead down to the ground that way. */
	@Test
	void noBoneHangsInTheWater() {
		for (int seed = 0; seed < 500; seed++) {
			List<Bone> bones = WhaleSkeleton.lay(new Random(seed)::nextInt);
			Set<Bone> held = new HashSet<>();
			Deque<Bone> open = new ArrayDeque<>();
			for (Bone bone : bones) {
				if (bone.rests() && held.add(bone)) {
					open.add(bone);
				}
			}
			while (!open.isEmpty()) {
				Bone from = open.poll();
				for (Bone to : bones) {
					int steps = Math.abs(from.along() - to.along()) + Math.abs(from.across() - to.across()) + Math.abs(from.height() - to.height());
					boolean near = Math.abs(from.along() - to.along()) <= 1 && Math.abs(from.across() - to.across()) <= 1
							&& Math.abs(from.height() - to.height()) <= 1;
					if (near && steps <= 2 && held.add(to)) {
						open.add(to);
					}
				}
			}
			assertEquals(bones.size(), held.size(), "loose bones with seed " + seed);
		}
	}

	@Test
	void itStaysInsideItsPlot() {
		for (int seed = 0; seed < 500; seed++) {
			for (Bone bone : WhaleSkeleton.lay(new Random(seed)::nextInt)) {
				assertTrue(bone.along() >= WhaleSkeleton.TAIL && bone.along() <= WhaleSkeleton.SNOUT, bone.toString());
				assertTrue(Math.abs(bone.across()) <= WhaleSkeleton.HALF_WIDTH, bone.toString());
				assertTrue(bone.height() >= 0 && bone.height() <= WhaleSkeleton.TALLEST, bone.toString());
			}
		}
	}

	private static int width(List<Bone> bones, int along) {
		return bones.stream().filter(b -> b.along() == along).mapToInt(b -> 2 * Math.abs(b.across()) + 1).max().orElse(0);
	}

	/** Seen from above: a head far wider than the tail, and jaws that close in towards the front without touching. */
	@Test
	void theHeadIsWideAndTheTailIsThin() {
		for (int seed = 0; seed < 100; seed++) {
			List<Bone> bones = WhaleSkeleton.lay(new Random(seed)::nextInt);
			assertEquals(7, width(bones, 5));
			for (int along = 8; along < WhaleSkeleton.SNOUT; along++) {
				assertTrue(width(bones, along + 1) <= width(bones, along), "the jaws spread at " + along);
			}
			assertTrue(bones.stream().noneMatch(b -> b.along() == WhaleSkeleton.SNOUT && b.across() == 0), "the jaws are shut");
			for (int along = WhaleSkeleton.TAIL; along <= -9; along++) {
				int here = along;
				assertEquals(1, bones.stream().filter(b -> b.along() == here).count(), "a thick tail at " + along);
			}
		}
	}
}
