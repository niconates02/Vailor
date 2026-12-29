package com.vailor.guide.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What the book says about one mod.
 *
 * @param order place in the book, smallest first
 * @param needs mods without which the chapter is not there
 * @param icon  item on its tab
 */
public record Chapter(String id, int order, List<String> needs, String icon, List<Page> pages) {
	public Chapter {
		if (!id.matches("[a-z0-9_]+")) {
			throw new IllegalArgumentException("not a chapter id: " + id);
		}
		if (pages.isEmpty()) {
			throw new IllegalArgumentException("chapter " + id + " is empty");
		}
		Set<String> ids = new HashSet<>();
		for (Page page : pages) {
			if (!ids.add(page.id())) {
				throw new IllegalArgumentException("chapter " + id + " has two pages called " + page.id());
			}
		}
		needs = List.copyOf(needs);
		pages = List.copyOf(pages);
	}
}
