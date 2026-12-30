package com.vailor.household.domain.elf;

/** Peoples of one build. The land a band comes in decides which, and it is for life. */
public enum Kind {
	COMMON, PALE, DAPPLED,
	/** One for each sort of cave. It shows in their skin, and all of them go in rags. */
	STONE, DEEPSLATE, DRIPSTONE, LUSH, SULFUR, ICE, SCULK, AMETHYST;

	public boolean isOfCaves() {
		return ordinal() >= STONE.ordinal();
	}
}
