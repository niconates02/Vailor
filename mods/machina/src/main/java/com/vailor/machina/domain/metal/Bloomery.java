package com.vailor.machina.domain.metal;

/**
 * The rules of a bloomery: charcoal and raw ore go in by turns, a layer of each at a time, and then burn together.
 * It gets a little more out of ore than a furnace does.
 */
public final class Bloomery {
	/** Pairs of layers. */
	public static final int MOST_CHARCOAL = 4;
	/** One charcoal carries this much ore. */
	public static final int ORE_TO_CHARCOAL = 2;
	public static final int MOST_ORE = MOST_CHARCOAL * ORE_TO_CHARCOAL;
	public static final int TICKS_TO_ORE = 100;

	/** What a charge leaves behind. */
	public record Yield(int ingots, int nuggets, int slag) {
	}

	private Bloomery() {
	}

	public static boolean takesCharcoal(int charcoal, int ore) {
		return charcoal < MOST_CHARCOAL && ore == charcoal * ORE_TO_CHARCOAL;
	}

	public static boolean takesOre(int charcoal, int ore) {
		return ore < charcoal * ORE_TO_CHARCOAL;
	}

	/** Layers one can see from above: 1 is charcoal, 2 ore on it, 3 charcoal again. */
	public static int layers(int charcoal, int ore) {
		return charcoal == 0 ? 0 : ore > (charcoal - 1) * ORE_TO_CHARCOAL ? charcoal * 2 : charcoal * 2 - 1;
	}

	public static int ticks(int ore) {
		return ore * TICKS_TO_ORE;
	}

	/** A sixth more metal than a furnace gives, and slag. */
	public static Yield yield(int ore) {
		int nuggets = ore * 9 + ore * 3 / 2;
		return new Yield(nuggets / 9, nuggets % 9, ore);
	}
}
