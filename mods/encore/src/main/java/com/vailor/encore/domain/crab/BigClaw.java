package com.vailor.encore.domain.crab;

/**
 * A crab's big claw, which it can let go of and grow again. Times are game ticks.
 *
 * @param wholeAt when it is, or was, fully grown
 */
public record BigClaw(long wholeAt) {
	/** Two days. */
	public static final int GROWS_FOR = 48000;
	public static final BigClaw WHOLE = new BigClaw(0);

	public enum Size {
		NONE,
		SMALL,
		WHOLE
	}

	public static BigClaw droppedAt(long now) {
		return new BigClaw(now + GROWS_FOR);
	}

	public Size size(long now) {
		return now >= wholeAt ? Size.WHOLE : wholeAt - now <= GROWS_FOR / 2 ? Size.SMALL : Size.NONE;
	}
}
