package com.vailor.household.domain.band;

import com.vailor.household.domain.elf.Kind;

/** The seven kinds of land where wild elves are about, and how rarely. The numbers stand in {@link Rarity}. */
public enum Haunt {
	SURFACE(Rarity.ON_THE_SURFACE, Rarity.ROAMS),
	CAVES(Rarity.IN_CAVES, Rarity.ROAMS),
	NETHER(Rarity.IN_THE_NETHER, Rarity.ROAMS),
	/** They live in its hollow, and do not leave it unless somebody drives them out. */
	GEODE(Rarity.IN_A_GEODE, Rarity.ROAMS_IN_A_GEODE),
	END(Rarity.IN_THE_END, Rarity.ROAMS),
	/** On the surface as well, but in forests that have elves of their own. */
	PALE_GARDEN(Rarity.IN_A_PALE_GARDEN, Rarity.ROAMS),
	DAPPLED_FOREST(Rarity.IN_A_DAPPLED_FOREST, Rarity.ROAMS);

	private final int oneIn;
	private final int roams;

	Haunt(int oneIn, int roams) {
		this.oneIn = oneIn;
		this.roams = roams;
	}

	/** The land where elves of a kind come. */
	public static Haunt of(Kind kind) {
		return switch (kind) {
			case COMMON -> SURFACE;
			case PALE -> PALE_GARDEN;
			case DAPPLED -> DAPPLED_FOREST;
			case STONE, DEEPSLATE, DRIPSTONE, LUSH, SULFUR, ICE, SCULK -> CAVES;
			case AMETHYST -> GEODE;
		};
	}

	public boolean isForest() {
		return this == PALE_GARDEN || this == DAPPLED_FOREST;
	}

	/** Under the sky, or under leaves at most. */
	public boolean isOpen() {
		return this == SURFACE || this == END || isForest();
	}

	/** One in so many chunks brings a band. */
	public int oneIn() {
		return oneIn;
	}

	/** As far as this from where they came. */
	public int roams() {
		return roams;
	}
}
