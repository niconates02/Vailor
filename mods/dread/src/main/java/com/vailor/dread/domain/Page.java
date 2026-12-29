package com.vailor.dread.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/** One torn page: one thing somebody learned about one horror. */
public record Page(Horror about, int number) implements Comparable<Page> {
	public static final int PER_HORROR = 3;

	/** Every page there is, in the order of the book. */
	public static final List<Page> ALL = Arrays.stream(Horror.values())
			.flatMap(horror -> IntStream.rangeClosed(1, PER_HORROR).mapToObj(number -> new Page(horror, number)))
			.toList();

	public Page {
		if (number < 1 || number > PER_HORROR) {
			throw new IllegalArgumentException("no such page: " + number);
		}
	}

	public String id() {
		return about.id() + "_" + number;
	}

	public static Optional<Page> byId(String id) {
		return ALL.stream().filter(page -> page.id().equals(id)).findFirst();
	}

	@Override
	public int compareTo(Page other) {
		return Integer.compare(ALL.indexOf(this), ALL.indexOf(other));
	}
}
