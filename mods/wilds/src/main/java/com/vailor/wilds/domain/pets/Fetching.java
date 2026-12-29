package com.vailor.wilds.domain.pets;

/** Which lying items a pet brings to its owner. Never one somebody else may be about to pick up. */
public final class Fetching {
	/** Ticks an item must lie. Whoever dropped it gets a moment to change their mind. */
	static final int LIES_FOR = 40;
	/** The owner can reach anything closer. This also stops a pet bringing the same item forever. */
	static final double IN_REACH = 4;
	static final double TOO_FAR = 24;
	static final double SOMEONE_ELSES = 5;

	/**
	 * @param lyingFor    ticks since it dropped
	 * @param toOwner     blocks from the item to the owner
	 * @param toStranger  blocks from the item to the nearest other player
	 * @param roomForIt   whether the owner could take any of it
	 */
	public record Lying(int lyingFor, double toOwner, double toStranger, boolean roomForIt) {
	}

	private Fetching() {
	}

	public static boolean isWorthIt(Lying item) {
		return item.roomForIt() && item.lyingFor() >= LIES_FOR && item.toOwner() > IN_REACH && item.toOwner() <= TOO_FAR
				&& item.toStranger() > SOMEONE_ELSES;
	}
}
