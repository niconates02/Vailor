package com.vailor.kingdom.domain.building;

import com.vailor.kingdom.domain.Spot;
import java.util.Collection;

/** A block-shaped area, both corners included. */
public record Box(Spot min, Spot max) {
	/** @throws IllegalArgumentException if there is nothing to put a box around */
	public static Box around(Collection<Spot> spots) {
		if (spots.isEmpty()) {
			throw new IllegalArgumentException("A box needs at least one spot");
		}
		int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		for (Spot spot : spots) {
			minX = Math.min(minX, spot.x());
			minY = Math.min(minY, spot.y());
			minZ = Math.min(minZ, spot.z());
			maxX = Math.max(maxX, spot.x());
			maxY = Math.max(maxY, spot.y());
			maxZ = Math.max(maxZ, spot.z());
		}
		return new Box(new Spot(minX, minY, minZ), new Spot(maxX, maxY, maxZ));
	}

	public boolean contains(Spot spot) {
		return spot.x() >= min.x() && spot.x() <= max.x() && spot.y() >= min.y() && spot.y() <= max.y()
				&& spot.z() >= min.z() && spot.z() <= max.z();
	}

	public Box grow(int by) {
		return new Box(min.offset(-by, -by, -by), max.offset(by, by, by));
	}

	public Spot middle() {
		return new Spot((min.x() + max.x()) / 2, min.y(), (min.z() + max.z()) / 2);
	}

	public int width() {
		return max.x() - min.x() + 1;
	}

	public int depth() {
		return max.z() - min.z() + 1;
	}
}
