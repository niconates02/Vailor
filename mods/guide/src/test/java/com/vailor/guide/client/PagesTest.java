package com.vailor.guide.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vailor.guide.domain.Book;
import com.vailor.guide.domain.Chapter;
import com.vailor.guide.domain.Page;
import com.vailor.guide.domain.Words;
import com.vailor.guide.infrastructure.ChapterFiles;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import net.minecraft.client.StringSplitter;
import org.junit.jupiter.api.Test;

/** Reads the whole book as it is written, and measures every page with the game's own letters. */
class PagesTest {
	private static final int MOST_WORDS = 62;
	private static final List<Chapter> WRITTEN = ChapterFiles.readAll(resource("/" + ChapterFiles.FOLDER));
	private static final JsonObject LANGUAGE = language();
	private static final StringSplitter SPLITTER = splitter();

	private static Path resource(String name) {
		try {
			return Path.of(Objects.requireNonNull(PagesTest.class.getResource(name), name).toURI());
		} catch (URISyntaxException e) {
			throw new IllegalStateException(e);
		}
	}

	private static JsonObject language() {
		try {
			return JsonParser.parseString(Files.readString(resource("/assets/vailor_guide/lang/en_us.json"))).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static StringSplitter splitter() {
		try (InputStream letters = PagesTest.class.getResourceAsStream("/assets/minecraft/textures/font/ascii.png")) {
			return new StringSplitter(new GlyphWidths(letters));
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static String words(String key) {
		assertTrue(LANGUAGE.has(key), "no words for " + key);
		return LANGUAGE.get(key).getAsString();
	}

	private static List<String> texts(Chapter chapter, Page page) {
		String key = Layout.key(chapter, page);
		if (page.kind() != Page.Kind.PLAN) {
			return List.of(words(key + ".text"));
		}
		List<String> steps = new ArrayList<>();
		for (int i = 1; i <= page.plan().steps().size(); i++) {
			steps.add(words(key + ".step" + i));
		}
		return steps;
	}

	/** With every mod, and with each mod missing, since a list or a line may then be another. */
	private static List<Predicate<String>> games() {
		Set<String> mods = new TreeSet<>();
		WRITTEN.forEach(chapter -> {
			mods.addAll(chapter.needs());
			chapter.pages().forEach(page -> mods.addAll(page.needs()));
		});
		List<Predicate<String>> games = new ArrayList<>(List.of(mod -> true, mod -> false));
		mods.forEach(missing -> games.add(mod -> !mod.equals(missing)));
		return games;
	}

	@Test
	void everyWordStandsOnItsPage() {
		List<String> wrong = new ArrayList<>();
		for (Predicate<String> game : games()) {
			Book book = new Book(WRITTEN, game);
			Layout layout = new Layout(book, PagesTest::words, SPLITTER);
			for (Book.Leaf leaf : book.leaves()) {
				int steps = leaf.page() != null && leaf.page().kind() == Page.Kind.PLAN ? leaf.page().plan().steps().size() : 1;
				for (int step = 0; step < steps; step++) {
					int titles = 0;
					for (Layout.Piece piece : layout.of(leaf, step)) {
						if (piece instanceof Layout.Line line) {
							titles += line.y() == 0 ? 1 : 0;
							if (line.y() + Layout.LINE > Layout.HEIGHT || line.x() < 0 || line.x() + SPLITTER.stringWidth(line.text()) > Layout.WIDTH + 1) {
								wrong.add(leaf.address() + " step " + step + ": " + line.text().getString(200));
							}
						} else if (piece instanceof Layout.Icon icon && (icon.x() + 16 > Layout.WIDTH || icon.y() + 16 > Layout.HEIGHT)) {
							wrong.add(leaf.address() + ": " + icon);
						}
					}
					if (titles != 1) {
						wrong.add(leaf.address() + ": the title has " + titles + " lines");
					}
				}
			}
		}
		assertEquals(List.of(), wrong);
	}

	@Test
	void pagesAreShort() {
		List<String> wordy = new ArrayList<>();
		for (Chapter chapter : WRITTEN) {
			for (Page page : chapter.pages()) {
				for (String text : texts(chapter, page)) {
					int count = text.split("\\s+").length;
					if (count > MOST_WORDS) {
						wordy.add(chapter.id() + "/" + page.id() + " has " + count + " words");
					}
				}
			}
		}
		assertEquals(List.of(), wordy);
	}

	@Test
	void everyLinkLeadsSomewhere() {
		Book book = new Book(WRITTEN, mod -> true);
		List<String> lost = new ArrayList<>();
		for (Chapter chapter : WRITTEN) {
			for (Page page : chapter.pages()) {
				texts(chapter, page).stream().flatMap(text -> Words.links(text).stream()).filter(link -> book.find(link).isEmpty())
						.forEach(link -> lost.add(chapter.id() + "/" + page.id() + " -> " + link));
			}
		}
		assertEquals(List.of(), lost);
	}

	/** Every chapter begins with three steps. */
	@Test
	void everyChapterSaysWhatToDoFirst() {
		for (Chapter chapter : WRITTEN) {
			words(Layout.key(chapter) + ".about");
			String first = texts(chapter, chapter.pages().getFirst()).getFirst();
			assertTrue(first.contains("*1.*") && first.contains("*2.*") && first.contains("*3.*"), chapter.id() + " has no three first steps");
		}
	}

	@Test
	void noWordsAreLeftOver() {
		Set<String> used = new TreeSet<>();
		for (Chapter chapter : WRITTEN) {
			used.add(Layout.key(chapter));
			used.add(Layout.key(chapter) + ".about");
			for (Page page : chapter.pages()) {
				String key = Layout.key(chapter, page);
				used.add(key);
				if (page.kind() != Page.Kind.PLAN) {
					used.add(key + ".text");
				} else {
					for (int i = 1; i <= page.plan().steps().size(); i++) {
						used.add(key + ".step" + i);
					}
				}
			}
		}
		Set<String> there = new TreeSet<>(LANGUAGE.keySet());
		there.removeIf(key -> !key.startsWith("guide."));
		assertEquals(used, there);
	}
}
