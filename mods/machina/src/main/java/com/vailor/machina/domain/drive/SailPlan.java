package com.vailor.machina.domain.drive;

import java.util.stream.IntStream;

/**
 * The arms of sails around a mill hub. A mill needs two arms opposite each other or all four, every
 * arm the same length, or it would shake itself apart.
 *
 * @param crossed all four arms, not two
 * @param upright which way a pair of arms points when there are two
 * @param length sails on each arm, 0 if the plan has a problem
 */
public record SailPlan(Problem problem, boolean crossed, boolean upright, int length) {
	public static final int SHORTEST = 2;
	public static final int LONGEST = 8;
	public static final double STRENGTH_PER_SAIL = 1;

	public enum Problem {
		NONE,
		NO_SAILS,
		UNEVEN,
		TOO_SHORT,
		TOO_LONG
	}

	/** The number of sails in a row on each side of the hub. */
	public static SailPlan of(int up, int down, int left, int right) {
		boolean upright = up > 0 || down > 0;
		boolean level = left > 0 || right > 0;
		int length = IntStream.of(up, down, left, right).max().getAsInt();
		Problem problem = Problem.NONE;
		if (length == 0) {
			problem = Problem.NO_SAILS;
		} else if (up != down || left != right || (upright && level && up != left)) {
			problem = Problem.UNEVEN;
		} else if (length < SHORTEST) {
			problem = Problem.TOO_SHORT;
		} else if (length > LONGEST) {
			problem = Problem.TOO_LONG;
		}
		return new SailPlan(problem, upright && level, upright, problem == Problem.NONE ? length : 0);
	}

	public boolean sound() {
		return problem == Problem.NONE;
	}

	public double strength() {
		return length * (crossed ? 4 : 2) * STRENGTH_PER_SAIL;
	}

	/** Whether the turning sails pass through the block this far across and up from the hub. */
	public boolean sweeps(int across, int up) {
		double reach = length + 0.5;
		return across * across + up * up <= reach * reach;
	}

	/** Whether one of the plan's own sails stands there while the mill is at rest. */
	public boolean holdsSail(int across, int up) {
		int far = Math.abs(across) + Math.abs(up);
		if (far == 0 || far > length || (across != 0 && up != 0)) {
			return false;
		}
		return crossed || (up != 0) == upright;
	}
}
