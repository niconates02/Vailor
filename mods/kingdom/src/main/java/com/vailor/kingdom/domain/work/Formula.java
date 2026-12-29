package com.vailor.kingdom.domain.work;

import java.util.List;

/**
 * A recipe as a worker sees it.
 *
 * @param makes the item made, and {@code count} how many at a time
 * @param needs one entry for each ingredient, naming every item that would do
 * @param unasked whether it is made without the ruler asking for it
 */
public record Formula(String id, Craft craft, String makes, int count, List<List<String>> needs, boolean unasked) {
	public Formula {
		needs = needs.stream().map(List::copyOf).toList();
	}
}
