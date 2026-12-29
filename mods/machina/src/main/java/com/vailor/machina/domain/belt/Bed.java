package com.vailor.machina.domain.belt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * What rides on one block of belt. Places run from 0 at the back edge to 1 at the front edge. The
 * belt may run either way. Loads keep their distance and queue up behind whatever cannot go on; a
 * load leaves this bed only in the same moment that something else accepts it.
 *
 * @param <T> what a load is
 */
public final class Bed<T> {
	/** The least distance between two loads, in blocks. */
	public static final double SPACING = 0.25;
	/** Blocks a belt moves for one turn of its shaft. */
	public static final double BLOCKS_PER_TURN = 2;
	private static final double HAIR = 1e-6;

	/** One load, where it is and where it was a tick ago. */
	public static final class Rider<T> {
		private T load;
		private double place;
		private double before;

		private Rider(T load, double place) {
			this.load = load;
			this.place = place;
			this.before = place;
		}

		public T load() {
			return load;
		}

		public double place() {
			return place;
		}

		/** The place between the last tick and this one. */
		public double place(double partOfTick) {
			return before + (place - before) * partOfTick;
		}
	}

	/** What lies beyond the edge that the belt runs towards. */
	public interface Exit<T> {
		/** How far beyond the edge the next load stands. At least {@link #SPACING} if nothing is in the way. */
		double clear();

		/**
		 * Takes the load, or as much of it as fits.
		 *
		 * @param past how far beyond the edge it has come
		 * @return what is left of the load, or nothing if all of it was taken
		 */
		Optional<T> take(T load, double past);
	}

	/** In order of place. */
	private final List<Rider<T>> riders = new ArrayList<>();
	private boolean held;

	/** Blocks a tick for a shaft that makes this many turns a minute. */
	public static double stepAt(double speed) {
		return speed / 60 / 20 * BLOCKS_PER_TURN;
	}

	public List<Rider<T>> riders() {
		return Collections.unmodifiableList(riders);
	}

	public boolean isEmpty() {
		return riders.isEmpty();
	}

	/** Whether the first load is waiting for room beyond the edge. */
	public boolean held() {
		return held;
	}

	/**
	 * Moves everything one tick on.
	 *
	 * @param step blocks to move, below 0 to run backwards
	 * @return whether anyone who saw the last tick would now guess wrong: a load left or changed, or
	 *     the queue at the edge started or stopped
	 */
	public boolean advance(double step, Exit<T> exit) {
		remember();
		if (step == 0 || riders.isEmpty()) {
			return false;
		}
		boolean wasHeld = held;
		boolean changed = false;
		held = false;
		double by = Math.abs(step);
		Rider<T> first = first(step);
		double clear = exit.clear();
		double now = travelled(first, step);
		if (now + by >= 1 && clear >= SPACING - HAIR) {
			double past = Math.clamp(clear - SPACING, 0, now + by - 1);
			Optional<T> left = exit.take(first.load, past);
			if (left.isEmpty()) {
				riders.remove(first);
				changed = true;
				if (riders.isEmpty()) {
					return true;
				}
				first = first(step);
				clear = Math.min(clear, past);
			} else {
				changed = !left.get().equals(first.load);
				first.load = left.get();
				clear = SPACING;
				held = true;
			}
		}
		double limit = 1 + Math.min(0, clear - SPACING);
		held |= travelled(first, step) + by > limit;
		queue(step, limit);
		return changed || held != wasHeld;
	}

	/**
	 * Moves everything on for someone who only watches: loads run a little over the edge until the
	 * news arrives where they went, and stay put while the first is held.
	 */
	public void watch(double step) {
		remember();
		if (step != 0 && !riders.isEmpty()) {
			queue(step, held ? travelled(first(step), step) : 1 + SPACING);
		}
	}

	/** Moves each load by the step, but none past the limit or into the load ahead, and none back. */
	private void queue(double step, double limit) {
		for (int i = 0; i < riders.size(); i++) {
			Rider<T> rider = riders.get(step > 0 ? riders.size() - 1 - i : i);
			double from = travelled(rider, step);
			double to = Math.max(from, Math.min(from + Math.abs(step), limit));
			rider.place = step > 0 ? to : 1 - to;
			limit = to - SPACING;
		}
	}

	private void remember() {
		for (Rider<T> rider : riders) {
			rider.before = rider.place;
		}
	}

	private Rider<T> first(double step) {
		return step > 0 ? riders.getLast() : riders.getFirst();
	}

	/** How far a load has come in the direction the belt runs. */
	private static double travelled(Rider<?> rider, double step) {
		return step > 0 ? rider.place : 1 - rider.place;
	}

	/** How far from one edge the nearest load stands, 1 if there is none. */
	public double clearFrom(boolean front) {
		if (riders.isEmpty()) {
			return 1;
		}
		return Math.max(0, front ? 1 - riders.getLast().place : riders.getFirst().place);
	}

	public boolean hasRoom(double place) {
		return riders.stream().allMatch(r -> Math.abs(r.place - place) >= SPACING - HAIR);
	}

	/** Puts a load down if there is room for it. */
	public boolean add(T load, double place) {
		if (!hasRoom(place)) {
			return false;
		}
		insert(load, place);
		return true;
	}

	private void insert(T load, double place) {
		int at = 0;
		while (at < riders.size() && riders.get(at).place <= place) {
			at++;
		}
		riders.add(at, new Rider<>(load, place));
	}

	/** Takes the load nearest to a place. */
	public Optional<T> takeNearest(double place) {
		Rider<T> nearest = null;
		for (Rider<T> rider : riders) {
			if (nearest == null || Math.abs(rider.place - place) < Math.abs(nearest.place - place)) {
				nearest = rider;
			}
		}
		riders.remove(nearest);
		return Optional.ofNullable(nearest).map(Rider::load);
	}

	/** Takes everything off. */
	public List<T> clear() {
		List<T> loads = riders.stream().map(Rider::load).toList();
		riders.clear();
		held = false;
		return loads;
	}

	/** Puts back what was saved. Loads that now stand too close are kept all the same. */
	public void restore(T load, double place) {
		insert(load, Double.isFinite(place) ? Math.clamp(place, 0, 1) : 0.5);
	}

	public void restoreHeld(boolean held) {
		this.held = held;
	}

	/** The bed now faces the other way; the loads stay where they are in the world. */
	public void turnRound() {
		Collections.reverse(riders);
		for (Rider<T> rider : riders) {
			rider.place = 1 - rider.place;
			rider.before = 1 - rider.before;
		}
	}
}
