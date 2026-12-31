package com.vailor.wilds.domain.opensea;

import com.vailor.wilds.domain.Spot;

/**
 * How a curious animal keeps somebody company: beside a swimmer on their way, and in wide circles round one
 * who stays where they are.
 *
 * @param distance blocks between the two
 * @param speed    blocks the animal swims in a tick when nothing hurries it
 */
public record Escort(double distance, double speed) {
	private static final double ON_THEIR_WAY = 0.04;
	private static final double LOOKS_AHEAD = 6;
	private static final double SLOWEST = 0.5;
	private static final double FASTEST = 2.4;

	public Escort {
		if (distance <= 0 || speed <= 0) {
			throw new IllegalArgumentException("an escort keeps some distance and moves");
		}
	}

	/**
	 * What to do now.
	 *
	 * @param x    where to swim to
	 * @param pace times its ordinary speed
	 */
	public record Plan(double x, double z, double pace) {
	}

	/** @param east,south blocks the swimmer moves in a tick */
	public Plan plan(Spot animal, Spot swimmer, double east, double south) {
		double dx = animal.x() - swimmer.x();
		double dz = animal.z() - swimmer.z();
		double going = Math.hypot(east, south);
		if (going < ON_THEIR_WAY) {
			// A quarter of the way round from where it is now, which at this distance makes a circle.
			double bearing = Math.atan2(dz, dx) + 0.8;
			double pace = Math.hypot(dx, dz) > 2 * distance ? 1.6 : 1;
			return new Plan(swimmer.x() + Math.cos(bearing) * distance, swimmer.z() + Math.sin(bearing) * distance, pace);
		}
		double wayX = east / going;
		double wayZ = south / going;
		// Whichever side it is on already.
		double side = dx * -wayZ + dz * wayX < 0 ? -distance : distance;
		double ahead = dx * wayX + dz * wayZ;
		double pace = Math.clamp(going / speed - ahead * 0.15, SLOWEST, FASTEST);
		return new Plan(swimmer.x() + wayX * (LOOKS_AHEAD + ahead) - wayZ * side, swimmer.z() + wayZ * (LOOKS_AHEAD + ahead) + wayX * side, pace);
	}
}
