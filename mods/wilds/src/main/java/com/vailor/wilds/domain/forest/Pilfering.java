package com.vailor.wilds.domain.forest;

/** What a raccoon may do to somebody's stores: take one plain piece of food a night, where a player could have. */
public final class Pilfering {
	/** Ticks before it dares again: more than half a day. */
	public static final int LIES_LOW_FOR = 12000;

	/**
	 * A chest or barrel.
	 *
	 * @param locked    asks for a key
	 * @param blocked   the lid cannot open
	 * @param untouched holds treasure nobody has looked at yet
	 * @param guarded   somebody is standing by
	 */
	public record Store(boolean locked, boolean blocked, boolean untouched, boolean guarded) {
	}

	private Pilfering() {
	}

	public static boolean canOpen(Store store) {
		return !store.locked() && !store.blocked() && !store.untouched() && !store.guarded();
	}

	/** @param altered named, enchanted or otherwise not as the item comes */
	public static boolean canTake(boolean food, boolean altered, boolean rare) {
		return food && !altered && !rare;
	}
}
