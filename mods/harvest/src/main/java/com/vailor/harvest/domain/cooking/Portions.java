package com.vailor.harvest.domain.cooking;

/** How much a pot gives. A pot never serves more portions than ingredients went into it. */
public final class Portions {
	public static final int POT_SIZE = 6;
	private static final int FEWEST_INGREDIENTS = 2;

	private Portions() {
	}

	public static int ofRecipe(int promised, int ingredients) {
		return Math.max(1, Math.min(promised, ingredients));
	}

	/**
	 * An unknown mix makes one bowl of plain stew for every two foods in it.
	 *
	 * @param foods     ingredients that are filling by themselves
	 * @param seasoning salt, milk and the like, which help but do not feed
	 * @return 0 when the mix is not a stew at all
	 */
	public static int ofPlainStew(int foods, int seasoning) {
		if (foods < 1 || foods + seasoning < FEWEST_INGREDIENTS) {
			return 0;
		}
		return Math.max(1, foods / 2);
	}
}
