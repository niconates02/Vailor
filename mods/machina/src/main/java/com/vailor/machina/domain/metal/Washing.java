package com.vailor.machina.domain.metal;

/**
 * What washing and roasting get out of ore. Raw metal gives two of scree in the gristjaw, and each of those a little more
 * metal with every step. All of it together, with what else is found, stays below three ingots for one raw ore.
 */
public final class Washing {
	/** In nuggets, for one piece. As plain scree it is worth an ingot. */
	public static final int WASHED = 10;
	public static final int ROASTED = 12;
	public static final int TICKS_TO_PIECE = 60;
	/** How often a nugget of another metal lies in the trough as well. */
	public static final double CHANCE = 0.125;

	private Washing() {
	}

	/** @param roll 0 to 1, by chance */
	public static boolean finds(double roll) {
		return roll < CHANCE;
	}
}
