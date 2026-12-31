package com.vailor.wilds.domain.opensea;

/** How brightly a jellyfish glows: not at all by day, softly once it is dark, and in between at dusk and dawn. */
public final class NightGlow {
	private static final float DAY = 14;
	private static final float NIGHT = 5;

	private NightGlow() {
	}

	/** @param skyLight what the sky gives, 15 at noon and 4 at midnight */
	public static float at(float skyLight) {
		return Math.clamp((DAY - skyLight) / (DAY - NIGHT), 0F, 1F);
	}
}
