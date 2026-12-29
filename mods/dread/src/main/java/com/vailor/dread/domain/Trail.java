package com.vailor.dread.domain;

import java.util.ArrayDeque;
import java.util.Deque;

/** The way one has come, so that others can walk exactly there. Remembers only so much of it. */
public final class Trail {
	/** Points nearer to each other than this say nothing new. */
	private static final double STEP = 0.25;

	private final double length;
	/** Newest first. */
	private final Deque<Spot> points = new ArrayDeque<>();
	private double held;

	/** @param length how much of the way to remember */
	public Trail(double length) {
		this.length = length;
	}

	public void add(Spot at) {
		Spot last = points.peekFirst();
		if (last != null) {
			double step = last.distanceTo(at);
			if (step < STEP) {
				return;
			}
			held += step;
		}
		points.addFirst(at);
		while (points.size() > 2 && held > length) {
			Spot oldest = points.removeLast();
			held -= oldest.distanceTo(points.peekLast());
		}
	}

	/** Where it was this far back along the way from {@code head}. With no more way remembered, the oldest place there is. */
	public Spot behind(Spot head, double distance) {
		Spot from = head;
		double left = distance;
		for (Spot point : points) {
			double step = from.distanceTo(point);
			if (step >= left && step > 0) {
				return from.towards(point, left / step);
			}
			left -= step;
			from = point;
		}
		return from;
	}
}
