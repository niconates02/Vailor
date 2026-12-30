package com.vailor.guide.domain;

import java.util.List;

/**
 * One page of a chapter. Its words are in the language file, under the chapter's and the page's id.
 *
 * @param needs    mods without which the page is left out, besides the one its chapter needs
 * @param items    shown in a row under the title; a click on one of them anywhere in the book leads here
 * @param recipe   id of a recipe to draw, or empty
 * @param station  id of the block the recipe is made at, when the recipe does not say so itself, or empty
 * @param creature id of the creature to show, with its data behind it if it needs any, or empty
 * @param plan     how to build something, layer by layer, or null
 */
public record Page(String id, List<String> needs, List<String> items, String recipe, String station, String creature, Plan plan) {
	public Page {
		if (!id.matches("[a-z0-9_]+")) {
			throw new IllegalArgumentException("not a page id: " + id);
		}
		needs = List.copyOf(needs);
		items = List.copyOf(items);
		int pictures = (items.isEmpty() ? 0 : 1) + (recipe.isEmpty() ? 0 : 1) + (creature.isEmpty() ? 0 : 1) + (plan == null ? 0 : 1);
		if (pictures > 1) {
			throw new IllegalArgumentException("page " + id + " has more than one picture");
		}
	}

	/** Every kind of page, by what is on it besides words. */
	public enum Kind {
		TEXT, ITEMS, RECIPE, CREATURE, PLAN
	}

	public Kind kind() {
		return !items.isEmpty() ? Kind.ITEMS : !recipe.isEmpty() ? Kind.RECIPE : !creature.isEmpty() ? Kind.CREATURE
				: plan != null ? Kind.PLAN : Kind.TEXT;
	}
}
