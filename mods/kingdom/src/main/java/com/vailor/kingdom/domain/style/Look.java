package com.vailor.kingdom.domain.style;

import java.util.regex.Pattern;

/**
 * How one block of a building looks.
 *
 * @param material what it is made of, the same for the planks, stairs and slabs of one wood
 * @param stone whether it stands on wet ground without rotting: stone, brick, sandstone
 */
public record Look(String material, Shape shape, boolean stone) {
	private static final Pattern FORM = Pattern.compile("(?<=^|:)stripped_|_(stairs|slab|planks|wall)$|(?<=brick|tile)s$");

	public enum Shape {
		PLAIN,
		/** A log or a pillar. */
		POST,
		/** Something to see through. */
		WINDOW,
		/** Stairs and slabs: what a slope is made of. */
		SLOPE
	}

	/** What a block is made of, by its id: planks, stairs and slabs of one wood are one material. */
	public static String materialOf(String block) {
		return FORM.matcher(block).replaceAll("");
	}
}
