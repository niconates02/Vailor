package com.vailor.guide.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * The bound book: the contents, then every chapter with its opening page, a list of its pages, and those
 * pages. Whatever needs a mod that is not there has been left out before the leaves are counted.
 */
public final class Book {
	/** Lines of a list that fit on one leaf. */
	public static final int LISTED_ON_A_LEAF = 15;
	/** Chapters on one leaf of the contents. */
	public static final int CHAPTERS_ON_A_LEAF = 4;

	public enum Kind {
		CONTENTS, PAGE, LIST
	}

	/**
	 * One side of paper.
	 *
	 * @param chapter null in the contents
	 * @param page    null unless the kind is PAGE
	 * @param listed  the pages listed on it, if the kind is LIST
	 * @param chapters the chapters on it, if the kind is CONTENTS
	 */
	public record Leaf(Kind kind, Chapter chapter, Page page, List<Page> listed, List<Chapter> chapters) {
		/** Where a reader is, in words that outlast a new edition of the book. */
		public String address() {
			return switch (kind) {
				case CONTENTS -> "";
				case LIST -> chapter.id();
				case PAGE -> chapter.id() + "/" + page.id();
			};
		}
	}

	private final List<Chapter> chapters;
	private final List<Leaf> leaves = new ArrayList<>();
	private final Predicate<String> present;

	/** @param present whether a mod is there */
	public Book(List<Chapter> written, Predicate<String> present) {
		this.present = present;
		this.chapters = written.stream().sorted(Comparator.comparingInt(Chapter::order))
				.filter(chapter -> chapter.needs().stream().allMatch(present))
				.map(chapter -> new Chapter(chapter.id(), chapter.order(), chapter.needs(), chapter.icon(),
						chapter.pages().stream().filter(page -> page.needs().stream().allMatch(present)).toList()))
				.toList();
		for (int from = 0; from == 0 || from < chapters.size(); from += CHAPTERS_ON_A_LEAF) {
			leaves.add(new Leaf(Kind.CONTENTS, null, null, List.of(), chapters.subList(from, Math.min(chapters.size(), from + CHAPTERS_ON_A_LEAF))));
		}
		for (Chapter chapter : chapters) {
			List<Page> rest = chapter.pages().subList(1, chapter.pages().size());
			leaves.add(new Leaf(Kind.PAGE, chapter, chapter.pages().getFirst(), List.of(), List.of()));
			// Evenly, so that no leaf has a single line on it.
			int lists = Math.ceilDiv(rest.size(), LISTED_ON_A_LEAF);
			for (int i = 0; i < lists; i++) {
				leaves.add(new Leaf(Kind.LIST, chapter, null, rest.subList(rest.size() * i / lists, rest.size() * (i + 1) / lists), List.of()));
			}
			rest.forEach(page -> leaves.add(new Leaf(Kind.PAGE, chapter, page, List.of(), List.of())));
		}
	}

	public boolean has(String mod) {
		return present.test(mod);
	}

	public List<Chapter> chapters() {
		return chapters;
	}

	public List<Leaf> leaves() {
		return List.copyOf(leaves);
	}

	public Leaf leaf(int number) {
		return leaves.get(number);
	}

	public int size() {
		return leaves.size();
	}

	/**
	 * The leaf a link leads to.
	 *
	 * @param address {@code chapter} for its opening page, or {@code chapter/page}
	 */
	public OptionalInt find(String address) {
		if (address.isEmpty()) {
			return OptionalInt.of(0);
		}
		return IntStream.range(1, leaves.size()).filter(i -> leaves.get(i).kind() == Kind.PAGE)
				.filter(i -> address.equals(leaves.get(i).address()) || address.equals(leaves.get(i).chapter().id())).findFirst();
	}

	/** The page that is about an item, or else the one that shows how it is made. */
	public Optional<Leaf> about(String item) {
		return leaves.stream().filter(leaf -> leaf.kind() == Kind.PAGE && leaf.page().items().contains(item)).findFirst()
				.or(() -> leaves.stream().filter(leaf -> leaf.kind() == Kind.PAGE && leaf.page().recipe().equals(item)).findFirst());
	}

	/** First leaf of the pair that lies open when this one is read. */
	public static int leftOf(int leaf) {
		return leaf - leaf % 2;
	}
}
