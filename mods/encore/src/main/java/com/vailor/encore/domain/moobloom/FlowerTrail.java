package com.vailor.encore.domain.moobloom;

/** When a moobloom leaves a flower behind: seldom, only while it walks, and never where there are plenty. */
public final class FlowerTrail {
	public static final int TICKS_BETWEEN = 2400;
	public static final double BLOCKS_BETWEEN = 12;
	public static final int PLENTY = 4;

	private int ticks;
	private double walked;

	public static FlowerTrail resume(int ticks, double walked) {
		FlowerTrail trail = new FlowerTrail();
		trail.ticks = Math.max(0, ticks);
		trail.walked = Double.isFinite(walked) ? Math.max(0, walked) : 0;
		return trail;
	}

	public int ticks() {
		return ticks;
	}

	public double walked() {
		return walked;
	}

	public void pass(int moreTicks, double moreBlocks) {
		ticks = Math.min(TICKS_BETWEEN, ticks + moreTicks);
		walked = Math.min(BLOCKS_BETWEEN, walked + moreBlocks);
	}

	public boolean isReady() {
		return ticks >= TICKS_BETWEEN && walked >= BLOCKS_BETWEEN;
	}

	/** Looks around once it is ready. Either way it starts again: a meadow is not asked every tick. */
	public boolean leaveFlower(int flowersNear) {
		if (!isReady()) {
			return false;
		}
		ticks = 0;
		walked = 0;
		return flowersNear < PLENTY;
	}
}
