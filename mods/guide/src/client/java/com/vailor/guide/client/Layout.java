package com.vailor.guide.client;

import com.vailor.guide.domain.Book;
import com.vailor.guide.domain.Chapter;
import com.vailor.guide.domain.Page;
import com.vailor.guide.domain.Plan;
import com.vailor.guide.domain.Words;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.client.StringSplitter;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Says what stands where on a leaf. It draws nothing and asks nothing of the running game, so that a test can
 * measure every page and a preview can show it. Places count from the top left corner of the area for words.
 */
public final class Layout {
	/** The area for words, the same at every size of the screen. */
	public static final int WIDTH = 120;
	public static final int HEIGHT = 156;
	public static final int LINE = 9;
	private static final int PARAGRAPH_GAP = 2;
	static final int BODY = 15;
	static final int SLOT = 18;
	public static final int CREATURE_HEIGHT = 57;
	private static final int PLAN_HEIGHT = 90;
	static final int PLAN_STEPS_Y = BODY + PLAN_HEIGHT + 2;
	private static final int ICONS_IN_A_ROW = 6;
	private static final int ICON_STEP = 20;
	private static final int CONTENTS_STEP = 32;

	static final int INK = 0xFF2B2118;
	private static final int TITLE = 0xFF7A3B12;
	private static final int LINK = 0xFF1B4F8F;
	static final int FAINT = 0xFF85735C;

	private static final Style WORDS = Style.EMPTY.withColor(INK).withoutShadow();

	/** Something on the page. */
	public sealed interface Piece {
	}

	public record Line(FormattedText text, int x, int y) implements Piece {
	}

	/** An item that shows its tooltip and leads to its page. */
	public record Icon(String item, int x, int y) implements Piece {
	}

	/** Room for a recipe; what is in it, only the server knows. */
	public record Recipe(String id, String station, int x, int y) implements Piece {
	}

	public record Creature(String id, int x, int y, int width, int height) implements Piece {
	}

	/** The blocks of a plan, as they stand after a step. */
	public record Scene(List<Plan.Block> blocks, View view, int y, int width, int height) implements Piece {
	}

	/** The small arrows of a plan. */
	public record Steps(int step, int of, int y) implements Piece {
	}

	private final Book book;
	private final UnaryOperator<String> language;
	private final StringSplitter splitter;

	/** @param language gives the words for a key */
	public Layout(Book book, UnaryOperator<String> language, StringSplitter splitter) {
		this.book = book;
		this.language = language;
		this.splitter = splitter;
	}

	public static String key(Chapter chapter) {
		return "guide.vailor_guide." + chapter.id();
	}

	public static String key(Chapter chapter, Page page) {
		return key(chapter) + "." + page.id();
	}

	/** @param step which step of a plan is shown, from 0 */
	public List<Piece> of(Book.Leaf leaf, int step) {
		List<Piece> pieces = new ArrayList<>();
		switch (leaf.kind()) {
			case CONTENTS -> contents(pieces, leaf);
			case LIST -> list(pieces, leaf);
			case PAGE -> page(pieces, leaf.chapter(), leaf.page(), step);
		}
		return pieces;
	}

	private void contents(List<Piece> pieces, Book.Leaf leaf) {
		title(pieces, language.apply("item.vailor_guide.guide"));
		int y = BODY + 5;
		for (Chapter chapter : leaf.chapters()) {
			pieces.add(new Icon(chapter.icon(), 0, y));
			pieces.add(new Line(link(language.apply(key(chapter)), chapter.id()), 22, y - 1));
			pieces.add(new Line(Component.literal(language.apply(key(chapter) + ".about")).withStyle(WORDS.withColor(FAINT)), 22, y + LINE + 1));
			y += CONTENTS_STEP;
		}
	}

	private void list(List<Piece> pieces, Book.Leaf leaf) {
		title(pieces, language.apply(key(leaf.chapter())));
		MutableComponent lines = Component.empty();
		for (Page page : leaf.listed()) {
			lines.append(lines.getSiblings().isEmpty() ? "" : "\n").append(link(language.apply(key(leaf.chapter(), page)), leaf.chapter().id() + "/" + page.id()));
		}
		words(pieces, lines, BODY + 2);
	}

	private void page(List<Piece> pieces, Chapter chapter, Page page, int step) {
		title(pieces, language.apply(key(chapter, page)));
		int y = BODY;
		String text = key(chapter, page) + ".text";
		switch (page.kind()) {
			case TEXT -> {
			}
			case ITEMS -> {
				for (int i = 0; i < page.items().size(); i++) {
					pieces.add(new Icon(page.items().get(i), i % ICONS_IN_A_ROW * ICON_STEP, y + i / ICONS_IN_A_ROW * ICON_STEP));
				}
				y += (page.items().size() + ICONS_IN_A_ROW - 1) / ICONS_IN_A_ROW * ICON_STEP;
			}
			case RECIPE -> {
				pieces.add(new Recipe(page.recipe(), page.station(), 0, y));
				y += 3 * SLOT + 4;
			}
			case CREATURE -> {
				pieces.add(new Creature(page.creature(), 0, y, WIDTH, CREATURE_HEIGHT));
				y += CREATURE_HEIGHT + 3;
			}
			case PLAN -> {
				Plan plan = page.plan();
				int shown = Math.clamp(step, 0, plan.steps().size() - 1);
				pieces.add(new Scene(plan.after(shown), View.of(plan, WIDTH, PLAN_HEIGHT), y, WIDTH, PLAN_HEIGHT));
				pieces.add(new Steps(shown, plan.steps().size(), PLAN_STEPS_Y));
				text = key(chapter, page) + ".step" + (shown + 1);
				y = PLAN_STEPS_Y + 13;
			}
		}
		MutableComponent paragraph = Component.empty();
		for (Words.Span span : Words.read(language.apply(text), book::has, address -> book.find(address).isPresent())) {
			String[] parts = span.text().split("\n", -1);
			for (int i = 0; i < parts.length; i++) {
				if (i > 0) {
					y = words(pieces, paragraph, y) + PARAGRAPH_GAP;
					paragraph = Component.empty();
				}
				paragraph.append(span.link().isEmpty() ? Component.literal(parts[i]).withStyle(style -> style.withBold(span.bold()))
						: link(parts[i], span.link()));
			}
		}
		words(pieces, paragraph, y);
	}

	private void title(List<Piece> pieces, String title) {
		MutableComponent text = Component.literal(title).withStyle(WORDS.withBold(true).withColor(TITLE));
		for (FormattedText line : splitter.splitLines(text, WIDTH, Style.EMPTY)) {
			pieces.add(new Line(line, (int) (WIDTH - splitter.stringWidth(line)) / 2, 0));
		}
	}

	private Component link(String words, String address) {
		return Component.literal(words).withStyle(WORDS.withColor(LINK).withUnderlined(true)
				.withClickEvent(new ClickEvent.ChangePage(book.find(address).orElse(0) + 1)));
	}

	/** @return where the next line would stand */
	private int words(List<Piece> pieces, Component text, int y) {
		for (FormattedText line : splitter.splitLines(text, WIDTH, WORDS)) {
			pieces.add(new Line(line, 0, y));
			y += LINE;
		}
		return y;
	}
}
