package com.vailor.wilds.dryland.domain;

import java.util.function.IntUnaryOperator;

/** How long a desert flower stays open: it opens when it gets water and wilts step by step over about three days. */
public final class RainBloom {
	/** Zero is shut. */
	public static final int SHUT = 0;
	public static final int FRESH = 4;
	/** How far from the desert's edge the rain of an ordinary shower is felt. A thunderstorm is felt everywhere. */
	public static final int SHOWER_REACH = 48;
	/** A plant is looked at about once in 68 seconds, so four steps of this take three days. */
	private static final int LOOKS_PER_STEP = 13;

	private RainBloom() {
	}

	/** @param below gives a random number from zero up to, but not including, its argument */
	public static int next(int bloom, boolean wet, IntUnaryOperator below) {
		if (wet) {
			return FRESH;
		}
		return bloom > SHUT && below.applyAsInt(LOOKS_PER_STEP) == 0 ? bloom - 1 : bloom;
	}
}
