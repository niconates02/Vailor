package com.vailor.machina.domain.metal;

/** What a metal does that its numbers do not say. The words for it are in the language file, under the name of the trait. */
public enum Trait {
	NONE(false, false, false),
	/** Bites the undead, and worn it shortens withering and poison. */
	SILVER(true, true, true),
	/** Digs faster the longer it digs, see {@link Momentum}. */
	MOMENTUM(true, false, false),
	/** Monsters slain with it leave more experience. Worn it only takes enchantments well. */
	LORE(true, true, true),
	/** Wears slowly, and boots of it soften a fall. */
	SPRING(true, true, true),
	/** Finds more in ores and on monsters. */
	LUCK(true, false, false),
	/** Tools last longest of all. */
	LASTING(true, false, false),
	/** As silver, but it bites harder and bites the creatures of the Nether as well. */
	BANE(true, true, true),
	/** Takes enchantments as gold does. */
	GILDED(true, true, true);

	/** Of a hundred, for each piece worn. */
	private static final int SILVER_SHORTENS = 15;
	/** One in so many finds has one more to it. */
	public static final int LUCKY_ONE_IN = 4;
	/** Taken off what a fall hurts. */
	public static final double SOFTENED = 0.4;

	private final boolean tools;
	private final boolean armor;
	private final boolean boots;

	Trait(boolean tools, boolean armor, boolean boots) {
		this.tools = tools;
		this.armor = armor;
		this.boots = boots;
	}

	/** Whether there is something to say of tools and weapons, of armor, and of boots. */
	public boolean onTools() {
		return tools;
	}

	public boolean onArmor() {
		return armor;
	}

	public boolean onBoots() {
		return boots;
	}

	/** Added to a full blow against those it is made for. */
	public float bite() {
		return this == SILVER ? 3 : this == BANE ? 5 : 0;
	}

	public boolean bitesNether() {
		return this == BANE;
	}

	public boolean shortens() {
		return this == SILVER || this == BANE;
	}

	/** How long withering or poison lasts on somebody in so many pieces of silver. */
	public static int shortened(int ticks, int pieces) {
		return ticks <= 0 || pieces <= 0 ? ticks : Math.max(1, ticks * (100 - SILVER_SHORTENS * Math.min(4, pieces)) / 100);
	}

	/** Half as much again, and never less than one. */
	public static int moreExperience(int experience) {
		return experience <= 0 ? 0 : (experience + 1) / 2;
	}
}
