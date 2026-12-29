package com.vailor.machina.domain.drive;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * One block of a drivetrain: where shafts join it, its teeth, and what it adds or takes.
 *
 * @param sockets the sides a shaft joins, and whether that shaft turns with the part or against it
 * @param axis the line the part turns about, which its teeth stand around
 * @param drive present while the part is a source
 * @param load strength the part takes at its own speed, 0 while idle
 * @param edges the ends of the belt on this part, if it has one
 */
public record Part(Map<Side, Ratio> sockets, Axis axis, Teeth teeth, Optional<Drive> drive, double load,
		Set<Edge> edges) {
	/** A large wheel has twice the teeth of a small one. */
	public enum Teeth {
		NONE(0),
		SMALL(8),
		LARGE(16);

		private final int count;

		Teeth(int count) {
			this.count = count;
		}

		public int count() {
			return count;
		}
	}

	public Part {
		sockets = Map.copyOf(sockets);
		edges = Set.copyOf(edges);
		Objects.requireNonNull(axis, "axis");
		Objects.requireNonNull(teeth, "teeth");
		Objects.requireNonNull(drive, "drive");
		if (!(load >= 0) || !Double.isFinite(load)) {
			throw new IllegalArgumentException("load cannot be " + load);
		}
	}

	private Part(Map<Side, Ratio> sockets, Axis axis, Teeth teeth) {
		this(sockets, axis, teeth, Optional.empty(), 0, Set.of());
	}

	/** Open at both ends of the axis. */
	public static Part shaft(Axis axis) {
		return gear(axis, Teeth.NONE);
	}

	/** A wheel with a shaft through it. */
	public static Part gear(Axis axis, Teeth teeth) {
		return new Part(Map.of(Side.of(axis, 1), Ratio.SAME, Side.of(axis, -1), Ratio.SAME), axis, teeth);
	}

	/** One shaft end only. */
	public static Part end(Side side) {
		return new Part(Map.of(side, Ratio.SAME), side.axis(), Teeth.NONE);
	}

	/** Joined to nothing, such as a clutch let go. */
	public static Part loose(Axis axis) {
		return new Part(Map.of(), axis, Teeth.NONE);
	}

	/**
	 * Two shafts meeting at a right angle. Seen from outside, each through its own opening, they turn
	 * opposite ways, as two bevelled wheels do.
	 */
	public static Part corner(Side one, Side other) {
		if (one.axis() == other.axis()) {
			throw new IllegalArgumentException("a corner joins two different axes");
		}
		Map<Side, Ratio> sockets = new EnumMap<>(Side.class);
		sockets.put(one, Ratio.SAME);
		sockets.put(other, one.sign() == other.sign() ? Ratio.REVERSED : Ratio.SAME);
		return new Part(sockets, one.axis(), Teeth.NONE);
	}

	/**
	 * A belt over a shaft that lies across it.
	 *
	 * @param rising whether the belt climbs one block towards its front
	 */
	public static Part belt(Side front, boolean rising) {
		if (front.axis() == Axis.Y) {
			throw new IllegalArgumentException("a belt cannot run straight up");
		}
		Part shaft = shaft(front.axis() == Axis.X ? Axis.Z : Axis.X);
		return new Part(shaft.sockets, shaft.axis, Teeth.NONE, Optional.empty(), 0,
				Set.of(new Edge(front, rising ? 1 : 0), new Edge(front.opposite(), 0)));
	}

	public Part driven(Drive by) {
		return new Part(sockets, axis, teeth, Optional.of(by), load, edges);
	}

	public Part loaded(double load) {
		return new Part(sockets, axis, teeth, drive, load, edges);
	}

	/**
	 * How far to turn a wheel's teeth so that they fall between its neighbours' teeth, in degrees.
	 * It follows from the place alone, so every wheel can work it out without asking the others.
	 */
	public static double toothOffset(Teeth teeth, Spot spot) {
		boolean odd = ((spot.x() + spot.y() + spot.z()) & 1) != 0;
		return switch (teeth) {
			case NONE -> 0;
			case SMALL -> odd ? 22.5 : 0;
			case LARGE -> odd ? 0 : 11.25;
		};
	}

	/** Whether two wheels would grow into each other instead of meshing. */
	public static boolean overlap(Part a, Spot at, Part b, Spot other) {
		if (a.teeth == Teeth.NONE || b.teeth == Teeth.NONE || a.axis != b.axis || at.equals(other)) {
			return false;
		}
		int x = Math.abs(at.x() - other.x());
		int y = Math.abs(at.y() - other.y());
		int z = Math.abs(at.z() - other.z());
		int along = switch (a.axis) {
			case X -> x;
			case Y -> y;
			case Z -> z;
		};
		if (along != 0 || Math.max(x, Math.max(y, z)) > 1) {
			return false;
		}
		int large = (a.teeth == Teeth.LARGE ? 1 : 0) + (b.teeth == Teeth.LARGE ? 1 : 0);
		boolean diagonal = x + y + z == 2;
		return diagonal ? large == 2 : large > 0;
	}
}
