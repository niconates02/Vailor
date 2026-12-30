package com.vailor.machina.domain.metal;

/**
 * How amounts in a melt are counted. A nugget is 64 grains, so that alloys in quarters stay whole numbers even when
 * they are made of alloys that are made of alloys.
 */
public final class Worth {
	public static final int NUGGET = 64;
	/** Also one raw lump, one scree, one gem or one dust. */
	public static final int INGOT = 9 * NUGGET;
	public static final int BLOCK = 9 * INGOT;

	private Worth() {
	}
}
