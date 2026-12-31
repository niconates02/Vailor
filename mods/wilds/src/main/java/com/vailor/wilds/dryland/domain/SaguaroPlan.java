package com.vailor.wilds.dryland.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * What one saguaro grows into: a straight trunk and one to three arms, each leaving the trunk at a height and to a side
 * of its own and then turning upwards.
 */
public record SaguaroPlan(int height, List<Arm> arms) {
	public static final int SHORTEST = 5;
	public static final int TALLEST = 7;
	public static final int MOST_ARMS = 3;

	/** @param at height on the trunk, 0 for the lowest block; @param side quarter turn from north; @param length blocks above the bend */
	public record Arm(int at, int side, int length) {
	}

	public enum Part { TRUNK, ELBOW, ARM }

	/** A block of it, counted from the foot. The side matters for a bend only. */
	public record Piece(int x, int y, int z, Part part, int side) {
	}

	/** @param below gives a random number from zero up to, but not including, its argument */
	public static SaguaroPlan make(IntUnaryOperator below) {
		int height = SHORTEST + below.applyAsInt(TALLEST - SHORTEST + 1);
		List<Integer> places = new ArrayList<>();
		for (int at = 1; at <= height - 3; at++) {
			places.add(at);
		}
		List<Integer> sides = new ArrayList<>(List.of(0, 1, 2, 3));
		int count = Math.min(places.size(), 1 + below.applyAsInt(MOST_ARMS));
		List<Arm> arms = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			int at = places.remove(below.applyAsInt(places.size()));
			int side = sides.remove(below.applyAsInt(sides.size()));
			// Never higher than the trunk itself.
			int length = Math.min(1 + below.applyAsInt(3), height - 1 - at);
			arms.add(new Arm(at, side, length));
		}
		return new SaguaroPlan(height, List.copyOf(arms));
	}

	/** Every block, in the order in which it grows: first the trunk, then one arm after the other. */
	public List<Piece> pieces() {
		List<Piece> pieces = new ArrayList<>();
		for (int y = 0; y < height; y++) {
			pieces.add(new Piece(0, y, 0, Part.TRUNK, 0));
		}
		for (Arm arm : arms) {
			int x = arm.side() == 1 ? 1 : arm.side() == 3 ? -1 : 0;
			int z = arm.side() == 2 ? 1 : arm.side() == 0 ? -1 : 0;
			pieces.add(new Piece(x, arm.at(), z, Part.ELBOW, arm.side()));
			for (int up = 1; up <= arm.length(); up++) {
				pieces.add(new Piece(x, arm.at() + up, z, Part.ARM, arm.side()));
			}
		}
		return pieces;
	}
}
