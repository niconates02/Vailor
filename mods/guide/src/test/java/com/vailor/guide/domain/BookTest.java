package com.vailor.guide.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class BookTest {
	private static Page page(String id, String... needs) {
		return new Page(id, List.of(needs), List.of(), "", "", "", null);
	}

	private static Chapter chapter(String id, int order, String mod, Page... pages) {
		return new Chapter(id, order, mod.isEmpty() ? List.of() : List.of(mod), "minecraft:book", List.of(pages));
	}

	@Test
	void chaptersStandInTheirOrderWithAListOfTheirPages() {
		Book book = new Book(List.of(chapter("second", 2, "", page("start")), chapter("first", 1, "", page("start"), page("more"))), mod -> true);
		assertEquals(List.of("", "first/start", "first", "first/more", "second/start"), book.leaves().stream().map(Book.Leaf::address).toList());
	}

	@Test
	void aLongListTakesMoreLeavesAndLosesNothing() {
		List<Page> pages = new ArrayList<>(List.of(page("start")));
		IntStream.range(0, 33).forEach(i -> pages.add(page("page" + i)));
		Book book = new Book(List.of(chapter("long", 1, "", pages.toArray(Page[]::new))), mod -> true);
		List<Book.Leaf> lists = book.leaves().stream().filter(leaf -> leaf.kind() == Book.Kind.LIST).toList();
		assertEquals(3, lists.size());
		assertEquals(pages.subList(1, pages.size()), lists.stream().flatMap(leaf -> leaf.listed().stream()).toList());
	}

	@Test
	void whatNeedsAMissingModIsNotThereAndNothingLeadsToIt() {
		List<Chapter> written = List.of(chapter("wilds", 1, "vailor_wilds", page("start")),
				chapter("together", 2, "", page("start"), page("both", "vailor_wilds", "vailor_harvest")));
		Book without = new Book(written, "vailor_harvest"::equals);
		assertTrue(without.find("wilds").isEmpty());
		assertTrue(without.find("together/both").isEmpty());
		assertEquals(1, without.chapters().size());
		Book with = new Book(written, mod -> true);
		assertEquals(1, with.find("wilds").orElseThrow());
		assertTrue(with.find("together/both").isPresent());
	}

	@Test
	void aLinkToAChapterOpensItsFirstPageAndNoWordsTheContents() {
		Book book = new Book(List.of(chapter("one", 1, "", page("start"), page("more"))), mod -> true);
		assertEquals(0, book.find("").orElseThrow());
		assertEquals(1, book.find("one").orElseThrow());
		assertEquals(3, book.find("one/more").orElseThrow());
		assertTrue(book.find("one/nothing").isEmpty());
	}

	@Test
	void anItemLeadsToThePageAboutIt() {
		Page about = new Page("aloe", List.of(), List.of("vailor_wilds:aloe_leaf"), "", "", "", null);
		Book book = new Book(List.of(chapter("one", 1, "", page("start"), about)), mod -> true);
		assertEquals("one/aloe", book.about("vailor_wilds:aloe_leaf").orElseThrow().address());
		assertTrue(book.about("minecraft:stone").isEmpty());
	}

	@Test
	void theLeftPageHasTheOddNumber() {
		assertEquals(4, Book.leftOf(4));
		assertEquals(4, Book.leftOf(5));
	}

	@Test
	void marksInTheWordsAreRead() {
		List<Words.Span> spans = Words.read("Make a *bed* from [wool](wilds/bed).", mod -> true, address -> true);
		assertEquals(List.of(new Words.Span("Make a ", false, ""), new Words.Span("bed", true, ""), new Words.Span(" from ", false, ""),
				new Words.Span("wool", false, "wilds/bed"), new Words.Span(".", false, "")), spans);
	}

	@Test
	void aLinkToNowhereBecomesWordsAndALineOfAMissingModGoes() {
		List<Words.Span> spans = Words.read("Look.\n@vailor_dread Beware.\nSee [it](dread/salt).", "vailor_wilds"::equals, address -> false);
		assertEquals("Look.\nSee it.", String.join("", spans.stream().map(Words.Span::text).toList()));
		assertTrue(spans.stream().allMatch(span -> span.link().isEmpty()));
		assertFalse(Words.read("@vailor_wilds Yes.", "vailor_wilds"::equals, address -> false).isEmpty());
	}

	@Test
	void aPlanMustFitItsPageAndExplainItsLetters() {
		var key = java.util.Map.of('a', "minecraft:stone");
		plan(key, "a a");
		assertThrows(IllegalArgumentException.class, () -> plan(key, "b"));
		assertThrows(IllegalArgumentException.class, () -> plan(key, "a".repeat(Plan.LARGEST + 1)));
		assertThrows(IllegalArgumentException.class, () -> new Plan(key, false, List.of(List.of(List.of("a"), List.of("a", "a")))));
	}

	private static Plan plan(java.util.Map<Character, String> key, String row) {
		return new Plan(key, false, List.of(List.of(List.of(row))));
	}

	@Test
	void aStepAddsToWhatStandsAlreadyAndIsNew() {
		var key = java.util.Map.of('a', "minecraft:stone", 'b', "minecraft:oak_log[axis=x]");
		Plan plan = new Plan(key, false, List.of(List.of(List.of("a", "aa"), List.of("", "a")), List.of(List.of("b", ""))));
		assertEquals(4, plan.after(0).size());
		assertEquals(4, plan.after(1).size());
		assertEquals(List.of(new Plan.Block(0, 1, 0, "minecraft:oak_log[axis=x]", true)), plan.after(1).stream().filter(Plan.Block::fresh).toList());
		assertEquals("minecraft:oak_log", plan.after(1).stream().filter(Plan.Block::fresh).findFirst().orElseThrow().id());
		assertTrue(plan.after(1).contains(new Plan.Block(0, 0, -1, "minecraft:stone", false)));
	}

	@Test
	void theContentsRunOverSeveralLeaves() {
		List<Chapter> chapters = IntStream.range(0, 8).mapToObj(i -> chapter("chapter" + i, i, "", page("start"))).toList();
		Book book = new Book(chapters, mod -> true);
		assertEquals(chapters.stream().map(Chapter::id).toList(), book.leaves().stream().filter(leaf -> leaf.kind() == Book.Kind.CONTENTS)
				.flatMap(leaf -> leaf.chapters().stream()).map(Chapter::id).toList());
		assertEquals(0, book.find("").orElseThrow());
		assertEquals(2, book.find("chapter0").orElseThrow());
	}
}
