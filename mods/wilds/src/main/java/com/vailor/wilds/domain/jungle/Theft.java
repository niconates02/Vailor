package com.vailor.wilds.domain.jungle;

/** What a wild monkey dares to snatch, and from whom. It only ever wants a plain piece of food. */
public final class Theft {
	static final double NOTICES_WITHIN = 10;

	/**
	 * What someone holds.
	 *
	 * @param precious golden, rare or enchanted
	 * @param wanted   fruit it would rather be given
	 */
	public record Held(boolean food, boolean tool, boolean worn, boolean named, boolean precious, boolean wanted) {
	}

	/**
	 * @param watching looking at the monkey
	 * @param careful  crouching, or busy eating it
	 * @param spared   creative, or robbed a short while ago
	 */
	public record Holder(double distance, boolean watching, boolean careful, boolean spared) {
	}

	private Theft() {
	}

	public static boolean canTake(Held held) {
		return held.food() && !held.tool() && !held.worn() && !held.named() && !held.precious() && !held.wanted();
	}

	public static boolean dares(Holder holder) {
		return holder.distance() <= NOTICES_WITHIN && !holder.watching() && !holder.careful() && !holder.spared();
	}
}
