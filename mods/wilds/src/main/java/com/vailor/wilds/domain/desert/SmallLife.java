package com.vailor.wilds.domain.desert;

/** How much small life one place holds. Of its own, so that it never takes the room of larger animals. */
public final class SmallLife {
	/** Blocks in every direction. */
	public static final int PLACE = 32;
	/** They appear no farther from a player than this. Nobody sees a beetle from farther off, and the few there may be are not wasted. */
	public static final int SEEN_WITHIN = 64;
	/** Small animals of all kinds together. */
	static final int MOST = 8;

	private SmallLife() {
	}

	public static boolean hasRoomFor(int all, int ofKind, int mostOfKind) {
		return all < MOST && ofKind < mostOfKind;
	}
}
