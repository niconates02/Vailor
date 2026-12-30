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

	/** Three wires are drawn of an ingot. */
	public static final int WIRE = INGOT / 3;

	/** What an ingot in old gear still gives when it is melted down. The rest has rusted and worn away. */
	public static final int SCRAP = 3 * NUGGET;

	private Worth() {
	}
}
