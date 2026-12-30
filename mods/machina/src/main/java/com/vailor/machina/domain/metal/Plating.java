package com.vailor.machina.domain.metal;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** A thin coat of metal on finished gear. A piece has one coat at a time, and what it is made of keeps all it can. The ids are in player saves. */
public enum Plating {
	/** Keeps the wet out: wears more slowly. */
	TIN,
	/** Hard: tougher armor, harder blows. */
	NICKEL,
	/** Bites the undead a little, and worn it shortens withering and poison a little. */
	SILVER,
	/** Piglins take it for gold, and so do enchantments. */
	GOLD;

	/** Of a coat of tin: one in so many knocks leaves no mark. */
	public static final int SPARED_ONE_IN = 4;
	public static final double TOUGHNESS = 1;
	public static final double DAMAGE = 1;
	/** Added to a full blow against the undead. Solid silver has more. */
	public static final float BITE = 2;
	/** Added to how well a piece takes enchantments. */
	public static final int ENCHANTS = 8;
	/** Of a hundred, for each piece worn. */
	private static final int SHORTENS = 8;

	/** Also the name of its metal in the {@link MetalBook}. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Optional<Plating> of(String metal) {
		return Arrays.stream(values()).filter(p -> p.id().equals(metal)).findFirst();
	}

	/** How long withering or poison lasts on somebody in so many silver-plated pieces. */
	public static int shortened(int ticks, int pieces) {
		return ticks <= 0 || pieces <= 0 ? ticks : Math.max(1, ticks * (100 - SHORTENS * Math.min(4, pieces)) / 100);
	}
}
