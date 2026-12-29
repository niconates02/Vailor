package com.vailor.dread.domain;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * What stands in one night book: the pages put into it, and the horrors its keeper faced and outlived.
 *
 * @param outlived the night each was first outlived, counted from 1
 */
public record NightNotes(Set<Page> pages, Map<Horror, Long> outlived) {
	public static final NightNotes EMPTY = new NightNotes(Set.of(), Map.of());

	public NightNotes {
		pages = Collections.unmodifiableSortedSet(new TreeSet<>(pages));
		Map<Horror, Long> inOrder = new EnumMap<>(Horror.class);
		inOrder.putAll(outlived);
		outlived = Collections.unmodifiableMap(inOrder);
	}

	/**
	 * What a page nobody has read yet turns out to say. It is always something new, as long as there is anything
	 * new: first about the horror it speaks of, then about any other. Luck decides what is found, not whether it helps.
	 */
	public Optional<Page> nextPage(Optional<Horror> about) {
		return Page.ALL.stream().filter(page -> !pages.contains(page))
				.min((a, b) -> {
					int fitting = Boolean.compare(about.filter(b.about()::equals).isPresent(), about.filter(a.about()::equals).isPresent());
					return fitting != 0 ? fitting : a.number() != b.number() ? Integer.compare(a.number(), b.number()) : a.compareTo(b);
				});
	}

	public NightNotes with(Page page) {
		SortedSet<Page> more = new TreeSet<>(pages);
		more.add(page);
		return new NightNotes(more, outlived);
	}

	/** The first time is the one that is written down. */
	public NightNotes withOutlived(Horror horror, long night) {
		if (outlived.containsKey(horror)) {
			return this;
		}
		Map<Horror, Long> more = new EnumMap<>(Horror.class);
		more.putAll(outlived);
		more.put(horror, night);
		return new NightNotes(pages, more);
	}
}
