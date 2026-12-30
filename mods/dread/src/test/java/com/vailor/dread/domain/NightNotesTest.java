package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NightNotesTest {
	private static NightNotes read(NightNotes notes, Horror about) {
		return notes.with(notes.nextPage(Optional.of(about)).orElseThrow());
	}

	@Test
	void eighteenPagesThreeForEach() {
		assertEquals(18, Page.ALL.size());
		for (Horror horror : Horror.values()) {
			assertEquals(horror == Horror.WIGHT ? 0 : 3, Page.ALL.stream().filter(page -> page.about() == horror).count());
		}
		assertThrows(IllegalArgumentException.class, () -> new Page(Horror.TARRIER, 4));
	}

	@Test
	void aPageSpeaksOfItsHorrorUntilThatIsAllTold() {
		NightNotes notes = NightNotes.EMPTY;
		for (int i = 0; i < 3; i++) {
			notes = read(notes, Horror.UNDERMIRE);
		}
		assertEquals(Set.of(new Page(Horror.UNDERMIRE, 1), new Page(Horror.UNDERMIRE, 2), new Page(Horror.UNDERMIRE, 3)), notes.pages());
		assertEquals(4, read(notes, Horror.UNDERMIRE).pages().size());
	}

	@Test
	void everyPageIsNewUntilAllAreFound() {
		NightNotes notes = NightNotes.EMPTY;
		for (int i = 1; i <= 18; i++) {
			notes = read(notes, Horror.TARRIER);
			assertEquals(i, notes.pages().size());
		}
		assertTrue(notes.nextPage(Optional.empty()).isEmpty());
	}

	@Test
	void theBookKeepsItsOrder() {
		NightNotes notes = NightNotes.EMPTY.with(new Page(Horror.CORTEGE, 1)).with(new Page(Horror.TARRIER, 2)).with(new Page(Horror.TARRIER, 1));
		assertEquals(List.of("tarrier_1", "tarrier_2", "cortege_1"), notes.pages().stream().map(Page::id).toList());
	}

	@Test
	void onlyTheFirstTimeIsWrittenDown() {
		NightNotes notes = NightNotes.EMPTY.withOutlived(Horror.SNUFFWICK, 4).withOutlived(Horror.SNUFFWICK, 9);
		assertEquals(4, notes.outlived().get(Horror.SNUFFWICK));
	}

	@Test
	void idsLeadBack() {
		for (Page page : Page.ALL) {
			assertEquals(Optional.of(page), Page.byId(page.id()));
		}
		assertEquals(Optional.empty(), Page.byId("tarrier_9"));
	}
}
