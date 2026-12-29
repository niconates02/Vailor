package com.vailor.machina.domain.drive;

/** Adds up how the water around a wheel pushes on its rim. */
public final class WaterPush {
	/** About one block of flowing water, so a trickle at an angle still counts and still water does not. */
	public static final double ENOUGH = 0.6;
	private final Axis axis;
	private double push;

	public WaterPush(Axis axis) {
		if (axis == Axis.Y) {
			throw new IllegalArgumentException("a water wheel stands upright");
		}
		this.axis = axis;
	}

	/** Water flowing along {@code flow}, at a place {@code x, y, z} blocks from the middle of the wheel. */
	public void add(int x, int y, int z, double flowX, double flowY, double flowZ) {
		push += axis == Axis.X ? y * flowZ - z * flowY : x * flowY - y * flowX;
	}

	/** 1 or -1 for the way the wheel turns, 0 if the push is too weak or cancels out. */
	public int direction() {
		return Math.abs(push) < ENOUGH ? 0 : push > 0 ? 1 : -1;
	}
}
