package com.vailor.machina.domain.lift;

import com.vailor.machina.domain.drive.Side;
import com.vailor.machina.domain.drive.Spot;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * What a windlass lifts and how it moves. A load goes up or down one whole block at a time, all of it
 * or none of it, and only into places that are free.
 */
public final class Haul {
	/** The most blocks one rope holds. */
	public static final int MOST = 64;
	/** The longest rope, in blocks. */
	public static final int ROPE = 24;
	/** Blocks of rope a turn of the drum winds. */
	public static final double BLOCKS_PER_TURN = 1.5;
	/** Blocks that take a strength of 1 to move, on top of what the drum itself takes. */
	public static final int BLOCKS_PER_STRENGTH = 8;
	public static final int DRUM = 2;
	/** However fast the shaft, riders must be able to keep up. */
	private static final int LEAST_TICKS = 5;
	private static final double TICKS_PER_MINUTE = 1200;

	private Haul() {
	}

	/**
	 * One block of travel.
	 *
	 * @param into where the load will be
	 * @param entering the places of {@code into} that something else could be in
	 * @param left the places the load leaves empty
	 */
	public record Step(Set<Spot> into, Set<Spot> entering, Set<Spot> left) {
	}

	/** Everything joined to the hook that is of the same kind, or nothing if that is too much for a rope. */
	public static Optional<Set<Spot>> grab(Spot hook, Predicate<Spot> same) {
		Set<Spot> held = new TreeSet<>(Set.of(hook));
		Deque<Spot> open = new ArrayDeque<>(held);
		while (!open.isEmpty()) {
			Spot spot = open.remove();
			for (Side side : Side.values()) {
				Spot next = spot.towards(side);
				if (!held.contains(next) && same.test(next)) {
					if (held.size() == MOST) {
						return Optional.empty();
					}
					held.add(next);
					open.add(next);
				}
			}
		}
		return Optional.of(held);
	}

	/** The next step up or down, or nothing if any place in the way is taken. */
	public static Optional<Step> step(Set<Spot> load, boolean up, Predicate<Spot> free) {
		Set<Spot> into = new TreeSet<>();
		load.forEach(spot -> into.add(spot.towards(up ? Side.UP : Side.DOWN)));
		Set<Spot> entering = new TreeSet<>(into);
		entering.removeAll(load);
		if (load.isEmpty() || !entering.stream().allMatch(free)) {
			return Optional.empty();
		}
		Set<Spot> left = new TreeSet<>(load);
		left.removeAll(into);
		return Optional.of(new Step(into, entering, left));
	}

	/** How long one block takes at a speed other than 0. */
	public static int ticksPerBlock(double speed) {
		return Math.max(LEAST_TICKS, (int) Math.round(TICKS_PER_MINUTE / (Math.abs(speed) * BLOCKS_PER_TURN)));
	}

	/** The load on the shaft. */
	public static double weight(int blocks) {
		return DRUM + (double) blocks / BLOCKS_PER_STRENGTH;
	}
}
