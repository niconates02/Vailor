package com.vailor.stonewake.domain;

import java.util.Comparator;
import java.util.List;
import java.util.stream.DoubleStream;

/** Where somebody stands who protects another and is not in the way. Seen from above, in blocks. */
public final class Footwork {
	/** So far in front of whoever it covers. */
	private static final double COVERS_AT = 1.5;
	private static final double IN_THE_WAY_WITHIN = 3.4;
	/** Slower than this, somebody is only turning around. */
	private static final double WALKS_FROM = 0.05;
	private static final double AHEAD = 0.7;
	private static final double BEHIND_AT = 3;
	/** So far to either side somebody has a thing before their eyes. */
	private static final double VIEW = 45;
	private static final double STANDS_AT = 3.6;
	/** From beside somebody to behind them. */
	private static final double[] BESIDE = {90, -90, 120, -120, 150, -150, 180};

	public record Spot(double x, double z) {
		private Spot minus(Spot other) {
			return new Spot(x - other.x, z - other.z);
		}

		private Spot plus(Spot other, double times) {
			return new Spot(x + other.x * times, z + other.z * times);
		}

		private double length() {
			return Math.hypot(x, z);
		}
	}

	private Footwork() {
	}

	/** Between the two, close to the one it covers, but never beyond the middle. */
	public static Spot between(Spot covered, Spot danger) {
		Spot way = danger.minus(covered);
		double away = way.length();
		return away < 1.0E-3 ? covered : covered.plus(way, Math.min(COVERS_AT, away / 2) / away);
	}

	/** Whether somebody who moves by such a step each tick is about to walk into the one who stands there. */
	public static boolean isInTheWay(Spot walker, Spot step, Spot stands) {
		Spot way = stands.minus(walker);
		double pace = step.length(), away = way.length();
		return pace >= WALKS_FROM && away < IN_THE_WAY_WITHIN && way.x * step.x + way.z * step.z >= AHEAD * pace * away;
	}

	/** Behind somebody who walks that way. */
	public static Spot behind(Spot walker, Spot step) {
		double pace = step.length();
		return pace == 0 ? walker : walker.plus(step, -BEHIND_AT / pace);
	}

	/** Whether somebody who looks that way has the one who stands there before their eyes. */
	public static boolean isInView(Spot eyes, Spot look, Spot stands) {
		return Math.abs(degrees(look, stands.minus(eyes))) < VIEW;
	}

	/** Good places to stand beside or behind somebody who looks that way, those first that are the shortest way around from where one stands. */
	public static List<Spot> besideOrBehind(Spot eyes, Spot look, Spot stands) {
		double now = degrees(look, stands.minus(eyes));
		return DoubleStream.of(BESIDE).boxed().sorted(Comparator.comparingDouble(side -> Math.abs(turn(side - now)))).map(side -> eyes.plus(turned(look, side), STANDS_AT / look.length())).toList();
	}

	/** Straight back from somebody, if there is no other place. */
	public static Spot back(Spot eyes, Spot stands) {
		Spot way = stands.minus(eyes);
		return way.length() == 0 ? stands : eyes.plus(way, STANDS_AT / way.length());
	}

	/** From one direction to another, from -180 to 180. */
	private static double degrees(Spot from, Spot to) {
		return Math.toDegrees(Math.atan2(from.x * to.z - from.z * to.x, from.x * to.x + from.z * to.z));
	}

	private static double turn(double degrees) {
		return Math.IEEEremainder(degrees, 360);
	}

	private static Spot turned(Spot way, double degrees) {
		double sin = Math.sin(Math.toRadians(degrees)), cos = Math.cos(Math.toRadians(degrees));
		return new Spot(way.x * cos - way.z * sin, way.x * sin + way.z * cos);
	}
}
