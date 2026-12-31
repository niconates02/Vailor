package com.vailor.wilds.dryland.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * Where the bones of a beast of long ago stick out of the sand. Height 0 is the ground itself, 1 the first block above
 * it. The beast faces along; its legs and belly are under the sand.
 *
 * @param eyes the hollows on both sides of the skull, which must stay open
 */
public record Skeleton(List<Bone> bones, List<Place> eyes) {
	public static final int REACH = 13;
	public static final int HALF_WIDTH = 5;
	public static final int TALLEST = 7;

	public enum Beast { LONG_NECK, GREAT_SKULL, MAMMOTH }

	/** Which way a bone runs: with the spine, across it, or upright. */
	public enum Grain { ALONG, ACROSS, UPRIGHT }

	public record Place(int along, int across, int height) {
		private Place mirrored() {
			return new Place(along, -across, height);
		}
	}

	public record Bone(Place place, Grain grain) {
	}

	/** @param below gives a random number from zero up to, but not including, its argument */
	public static Skeleton of(Beast beast, IntUnaryOperator below) {
		Digger digger = new Digger(below);
		switch (beast) {
			case LONG_NECK -> digger.longNeck();
			case GREAT_SKULL -> digger.greatSkull();
			case MAMMOTH -> digger.mammoth();
		}
		digger.eyes.forEach(digger.bones::remove);
		return new Skeleton(digger.bones.entrySet().stream().map(bone -> new Bone(bone.getKey(), bone.getValue())).toList(),
				List.copyOf(digger.eyes));
	}

	private static final class Digger {
		private final Map<Place, Grain> bones = new LinkedHashMap<>();
		private final List<Place> eyes = new ArrayList<>();
		private final IntUnaryOperator below;

		Digger(IntUnaryOperator below) {
			this.below = below;
		}

		void bone(int along, int across, int height, Grain grain) {
			bones.putIfAbsent(new Place(along, across, height), grain);
		}

		/** A row across the beast, as far to the left as to the right. */
		void row(int along, int half, int height, Grain grain) {
			for (int across = -half; across <= half; across++) {
				bone(along, across, height, grain);
			}
		}

		/** Bones in one unbroken line through these points. */
		void chain(Place... points) {
			for (int i = 1; i < points.length; i++) {
				Place from = points[i - 1];
				Place to = points[i];
				int steps = Math.max(Math.abs(to.along() - from.along()),
						Math.max(Math.abs(to.across() - from.across()), Math.abs(to.height() - from.height())));
				Place last = from;
				bone(from.along(), from.across(), from.height(), Grain.ALONG);
				for (int step = 1; step <= steps; step++) {
					double part = (double) step / steps;
					Place next = new Place(between(from.along(), to.along(), part), between(from.across(), to.across(), part),
							between(from.height(), to.height(), part));
					if (next.height() != last.height()) {
						bone(last.along(), last.across(), next.height(), Grain.UPRIGHT);
					}
					if (next.across() != last.across()) {
						bone(last.along(), next.across(), next.height(), Grain.ACROSS);
					}
					bone(next.along(), next.across(), next.height(), Grain.ALONG);
					last = next;
				}
			}
		}

		void bothChains(Place... points) {
			chain(points);
			chain(java.util.Arrays.stream(points).map(Place::mirrored).toArray(Place[]::new));
		}

		private static int between(int from, int to, double part) {
			return (int) Math.round(from + (to - from) * part);
		}

		void eye(int along, int across, int height) {
			eyes.add(new Place(along, across, height));
			eyes.add(new Place(along, -across, height));
		}

		/** Out from the spine and down into the sand on both sides. Now and then one of the two is broken off. */
		void ribs(int along, int reach) {
			int top = bones.keySet().stream().filter(bone -> bone.along() == along && bone.across() == 0).mapToInt(Place::height).max().orElseThrow();
			int broken = below.applyAsInt(5);
			for (int side = -1; side <= 1; side += 2) {
				if (broken == side + 1) {
					bone(along, side, top, Grain.ACROSS);
					bone(along, side * reach, 1, Grain.UPRIGHT);
					continue;
				}
				for (int across = 1; across < reach; across++) {
					bone(along, side * across, top, Grain.ACROSS);
				}
				for (int height = top - 1; height >= 1; height--) {
					bone(along, side * reach, height, Grain.UPRIGHT);
				}
			}
		}

		private int eitherWay() {
			return below.applyAsInt(2) == 0 ? 1 : -1;
		}

		void longNeck() {
			int bend = eitherWay();
			chain(new Place(-13, -3 * bend, 0), new Place(-10, -2 * bend, 1), new Place(-6, 0, 1), new Place(-3, 0, 3),
					new Place(-1, 0, 4), new Place(2, 0, 4), new Place(4, 0, 6), new Place(6, bend, 6), new Place(9, 2 * bend, 2));
			ribs(2, 3);
			ribs(0, 3);
			ribs(-2, 3);
			ribs(-4, 2);
			// A small, flat skull, chin on the sand.
			for (int along = 9; along <= 13; along++) {
				int half = along < 12 ? 1 : 0;
				int top = along == 10 ? 3 : along < 12 ? 2 : 1;
				for (int across = 2 * bend - half; across <= 2 * bend + half; across++) {
					for (int height = 1; height <= top; height++) {
						bone(along, across, height, Grain.ALONG);
					}
				}
			}
			eyes.add(new Place(10, 2 * bend + 1, 2));
			eyes.add(new Place(10, 2 * bend - 1, 2));
		}

		void greatSkull() {
			// Brow, snout and cheeks, from the back of the head to its tip.
			int[] top = {5, 6, 6, 6, 5, 5, 5, 5, 5, 4};
			int[] half = {1, 2, 2, 2, 2, 2, 2, 2, 1, 1};
			for (int i = 0; i < top.length; i++) {
				for (int height = i < 3 ? 3 : 4; height <= top[i]; height++) {
					row(i, half[i], height, i < 3 ? Grain.ACROSS : Grain.ALONG);
				}
			}
			eye(3, 2, 5);
			eye(8, 1, 4);
			// The lower jaw lies open on the sand and carries teeth, as the upper one does between them.
			for (int side = -1; side <= 1; side += 2) {
				bone(1, 2 * side, 2, Grain.UPRIGHT);
				for (int along = 1; along <= 7; along++) {
					bone(along, 2 * side, 1, Grain.ALONG);
				}
				bone(8, side, 1, Grain.ALONG);
				bone(4, 2 * side, 3, Grain.UPRIGHT);
				bone(6, 2 * side, 3, Grain.UPRIGHT);
				bone(7, 2 * side, 2, Grain.UPRIGHT);
				bone(9, side, 3, Grain.UPRIGHT);
			}
			row(9, 1, 1, Grain.ACROSS);
			// What follows sinks away: a neck and the tops of some ribs.
			chain(new Place(-1, 0, 4), new Place(-3, 0, 3), new Place(-7, 0, 2), new Place(-11, eitherWay(), 0));
			ribs(-3, 3);
			ribs(-5, 3);
			ribs(-7, 2);
		}

		void mammoth() {
			// The back: a hump over the shoulders, then sloping down to a short tail.
			chain(new Place(-10, 0, 1), new Place(-8, 0, 3), new Place(-5, 0, 4), new Place(-2, 0, 5), new Place(0, 0, 5));
			ribs(-1, 3);
			ribs(-3, 3);
			ribs(-5, 3);
			ribs(-7, 2);
			// A high, domed head that narrows to where the trunk was.
			for (int along = 1; along <= 4; along++) {
				for (int height = along == 4 ? 2 : 3; height <= (along == 1 ? 5 : 6); height++) {
					row(along, along == 4 ? 1 : 2, height, Grain.UPRIGHT);
				}
			}
			row(2, 1, TALLEST, Grain.ACROSS);
			row(3, 1, TALLEST, Grain.ACROSS);
			eye(3, 2, 4);
			// Tusks: down and outwards, then up and in again.
			bothChains(new Place(4, 1, 2), new Place(5, 2, 1), new Place(7, 4, 1), new Place(9, 4, 2), new Place(10, 3, 4), new Place(10, 2, 5));
			bone(1, 2, 2, Grain.UPRIGHT);
			bone(1, -2, 2, Grain.UPRIGHT);
			bone(1, 2, 1, Grain.UPRIGHT);
			bone(1, -2, 1, Grain.UPRIGHT);
		}
	}
}
