package com.vailor.wilds.domain;

import java.util.Collection;

/** A point inside one dimension. */
public record Spot(double x, double y, double z) {
	public double distanceSquaredTo(Spot other) {
		double dx = x - other.x, dy = y - other.y, dz = z - other.z;
		return dx * dx + dy * dy + dz * dz;
	}

	public boolean within(double distance, Spot other) {
		return distanceSquaredTo(other) <= distance * distance;
	}

	public static Spot middleOf(Collection<HerdMember> members) {
		if (members.isEmpty()) {
			throw new IllegalArgumentException("no members");
		}
		double x = 0, y = 0, z = 0;
		for (HerdMember member : members) {
			x += member.at().x();
			y += member.at().y();
			z += member.at().z();
		}
		int n = members.size();
		return new Spot(x / n, y / n, z / n);
	}
}
