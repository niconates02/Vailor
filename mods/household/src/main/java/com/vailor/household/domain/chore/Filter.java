package com.vailor.household.domain.chore;

import java.util.ArrayList;
import java.util.List;

/**
 * Which goods a chore is about.
 *
 * @param items ids of items; none means anything
 * @param allBut whether it is about everything except those
 */
public record Filter(List<String> items, boolean allBut) {
	public static final int MOST = 9;
	public static final Filter ANYTHING = new Filter(List.of(), false);

	public Filter {
		items = items.stream().distinct().limit(MOST).toList();
	}

	public boolean lets(String item) {
		return items.isEmpty() || items.contains(item) != allBut;
	}

	/** Whether the player has asked for this very thing. */
	public boolean names(String item) {
		return !allBut && items.contains(item);
	}

	public Filter with(String item) {
		var more = new ArrayList<>(items);
		more.add(item);
		return new Filter(more, allBut);
	}

	public Filter without(String item) {
		return new Filter(items.stream().filter(other -> !other.equals(item)).toList(), allBut);
	}

	public Filter turned() {
		return new Filter(items, !allBut);
	}
}
