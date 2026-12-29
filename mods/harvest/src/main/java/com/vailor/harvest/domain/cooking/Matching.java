package com.vailor.harvest.domain.cooking;

import java.util.Arrays;

/** Whether a set of ingredients is exactly what a recipe asks for, in whatever order they went in. */
public final class Matching {
	/** Whether the ingredient at one place satisfies the want at another. */
	@FunctionalInterface
	public interface Fit {
		boolean test(int want, int ingredient);
	}

	private Matching() {
	}

	/** Every want gets its own ingredient and nothing is left over. One ingredient may fit several wants. */
	public static boolean exact(int wants, int ingredients, Fit fit) {
		if (wants != ingredients) {
			return false;
		}
		int[] wantOf = new int[ingredients];
		Arrays.fill(wantOf, -1);
		for (int want = 0; want < wants; want++) {
			if (!assign(want, wantOf, new boolean[ingredients], fit)) {
				return false;
			}
		}
		return true;
	}

	/** Gives the want an ingredient, moving earlier wants to other ingredients where that helps. */
	private static boolean assign(int want, int[] wantOf, boolean[] tried, Fit fit) {
		for (int i = 0; i < wantOf.length; i++) {
			if (!tried[i] && fit.test(want, i)) {
				tried[i] = true;
				if (wantOf[i] < 0 || assign(wantOf[i], wantOf, tried, fit)) {
					wantOf[i] = want;
					return true;
				}
			}
		}
		return false;
	}
}
