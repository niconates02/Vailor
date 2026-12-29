package com.vailor.machina.domain.machine;

import java.util.function.IntSupplier;

/**
 * The fire under an engine. While the engine cannot turn, or is told to rest, the fire is banked:
 * it neither burns down nor takes new fuel, so no fuel is wasted.
 */
public final class FuelFire {
	public enum Status {
		NO_FUEL,
		BANKED,
		BURNING
	}

	private int ticksLeft;
	private int ticksTotal;

	/**
	 * @param turning whether the engine turned this tick
	 * @param fuelWaiting whether there is fuel to take
	 * @param takeFuel uses up one fuel item and returns its burning time, or 0 if there is none
	 */
	public Status burn(boolean turning, boolean fuelWaiting, IntSupplier takeFuel) {
		if (!hot(fuelWaiting)) {
			return Status.NO_FUEL;
		}
		if (!turning) {
			return Status.BANKED;
		}
		if (ticksLeft == 0) {
			int ticks = takeFuel.getAsInt();
			restore(ticks, ticks);
			if (ticksLeft == 0) {
				return Status.NO_FUEL;
			}
		}
		ticksLeft--;
		return Status.BURNING;
	}

	/** Whether the engine can pull: something burns or is about to. */
	public boolean hot(boolean fuelWaiting) {
		return ticksLeft > 0 || fuelWaiting;
	}

	public void restore(int ticksLeft, int ticksTotal) {
		this.ticksLeft = Math.max(0, ticksLeft);
		this.ticksTotal = Math.max(this.ticksLeft, ticksTotal);
	}

	public int ticksLeft() {
		return ticksLeft;
	}

	public int ticksTotal() {
		return ticksTotal;
	}
}
