package com.vailor.machina.domain.drive;

/** One face of a block. */
public enum Side {
	DOWN(Axis.Y, -1),
	UP(Axis.Y, 1),
	NORTH(Axis.Z, -1),
	SOUTH(Axis.Z, 1),
	WEST(Axis.X, -1),
	EAST(Axis.X, 1);

	private final Axis axis;
	private final int sign;

	Side(Axis axis, int sign) {
		this.axis = axis;
		this.sign = sign;
	}

	public Axis axis() {
		return axis;
	}

	/** 1 towards the positive end of the axis, -1 towards the negative end. */
	public int sign() {
		return sign;
	}

	public Side opposite() {
		return of(axis, -sign);
	}

	public static Side of(Axis axis, int sign) {
		return switch (axis) {
			case X -> sign > 0 ? EAST : WEST;
			case Y -> sign > 0 ? UP : DOWN;
			case Z -> sign > 0 ? SOUTH : NORTH;
		};
	}
}
