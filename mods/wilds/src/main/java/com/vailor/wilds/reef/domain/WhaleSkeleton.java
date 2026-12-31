package com.vailor.wilds.reef.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * Where the bones of a sunken whale lie: a long skull between its open jaws, a spine held up by curved ribs that are
 * largest behind the head, and a tail that thins out, bends a little and sinks into the mud. Height 0 is the sea floor itself, 1 the first block above it.
 */
public final class WhaleSkeleton {
	public static final int TAIL = -13;
	public static final int SNOUT = 14;
	public static final int HALF_WIDTH = 4;
	public static final int TALLEST = 4;

	/** The eye hollows lie on both sides of the back of the skull, that far out and that high. */
	public static final int EYE_ALONG = 5;
	public static final int EYE_ACROSS = 3;
	public static final int EYE_HEIGHT = 2;

	/** Half the width of the skull from its back to its tip, and of the opening between the jaws beside it. */
	private static final int BACK = 4;
	private static final int[] SKULL = {3, 3, 3, 2, 1, 1, 0, 0, 0};
	private static final int[] SKULL_TOP = {3, 3, 2, 2, 2, 1, 1, 1, 1};
	private static final int[] JAWS = {4, 4, 4, 3, 3, 3, 2, 2, 1};

	/** Which way a bone runs: with the spine, across it, or upright. */
	public enum Grain { ALONG, ACROSS, UPRIGHT }

	/** @param rests whether the bone goes down until it meets the ground, where the ground is lower than expected */
	public record Bone(int along, int across, int height, Grain grain, boolean rests) {
	}

	private record Place(int along, int across, int height) {
	}

	private final Map<Place, Bone> bones = new LinkedHashMap<>();
	private final IntUnaryOperator below;

	private WhaleSkeleton(IntUnaryOperator below) {
		this.below = below;
	}

	/** @param below gives a random number from zero up to, but not including, its argument */
	public static List<Bone> lay(IntUnaryOperator below) {
		WhaleSkeleton whale = new WhaleSkeleton(below);
		whale.skull();
		whale.chest();
		whale.tail();
		return new ArrayList<>(whale.bones.values());
	}

	private void bone(int along, int across, int height, Grain grain) {
		bones.put(new Place(along, across, height), new Bone(along, across, height, grain, height <= 1));
	}

	private void both(int along, int across, int height, Grain grain) {
		bone(along, across, height, grain);
		bone(along, -across, height, grain);
	}

	private void skull() {
		for (int i = 0; i < SKULL.length; i++) {
			int along = BACK + i;
			for (int across = -SKULL[i]; across <= SKULL[i]; across++) {
				for (int height = 1; height <= SKULL_TOP[i]; height++) {
					boolean eye = along == EYE_ALONG && Math.abs(across) >= EYE_ACROSS - 1 && height == EYE_HEIGHT;
					boolean corner = along == BACK && Math.abs(across) == 3 && height == 3;
					if (!eye && !corner) {
						bone(along, across, height, i < 3 ? Grain.ACROSS : Grain.ALONG);
					}
				}
			}
		}
		// The crown, where the spine takes hold.
		for (int across = -1; across <= 1; across++) {
			bone(BACK, across, TALLEST, Grain.ACROSS);
		}
		// The jaws lie open on the ground, wide at the hinge and almost together in front.
		for (int i = 0; i < JAWS.length; i++) {
			both(SNOUT - JAWS.length + 1 + i, JAWS[i], 1, Grain.ALONG);
		}
	}

	private void chest() {
		for (int along = BACK - 1; along >= -6; along--) {
			bone(along, 0, along >= -1 ? TALLEST : along >= -4 ? 3 : 2, Grain.ALONG);
		}
		// The second and the last pair always stand, so the spine never hangs in the water.
		for (int side = -1; side <= 1; side += 2) {
			rib(2, HALF_WIDTH, TALLEST, side, false);
			rib(0, HALF_WIDTH, TALLEST, side, true);
			rib(-2, 3, 3, side, false);
			rib(-4, 2, 3, side, true);
		}
	}

	/** Out from the spine, down in a bow, and in again at the foot. */
	private void rib(int along, int reach, int top, int side, boolean sound) {
		if (!sound && below.applyAsInt(4) == 0) {
			// Broken: a stump on the spine, the foot still standing, and the rest beside it.
			bone(along, side, top, Grain.ACROSS);
			bone(along, side * reach, 1, Grain.UPRIGHT);
			bone(along - 1, side * (reach - 1), 1, Grain.ALONG);
			return;
		}
		for (int across = 1; across < reach; across++) {
			bone(along, side * across, top, Grain.ACROSS);
		}
		for (int height = top - 1; height >= 2; height--) {
			bone(along, side * reach, height, Grain.UPRIGHT);
		}
		bone(along, side * Math.max(2, reach - 1), 1, Grain.UPRIGHT);
	}

	private void tail() {
		int bend = below.applyAsInt(2) == 0 ? 1 : -1;
		both(-6, 1, 2, Grain.ACROSS);
		both(-8, 1, 1, Grain.ACROSS);
		bone(-7, 0, 1, Grain.ALONG);
		bone(-8, 0, 1, Grain.ALONG);
		bone(-9, bend, 1, Grain.ALONG);
		bone(-10, bend, 1, Grain.ALONG);
		bone(-11, 2 * bend, 1, Grain.ALONG);
		bone(-12, 2 * bend, 0, Grain.ALONG);
		bone(TAIL, 3 * bend, 0, Grain.ALONG);
	}
}
