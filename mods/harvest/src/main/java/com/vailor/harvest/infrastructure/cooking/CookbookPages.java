package com.vailor.harvest.infrastructure.cooking;

import com.vailor.harvest.domain.cooking.Cookbook;
import com.vailor.harvest.domain.cooking.Dish;
import com.vailor.harvest.domain.cooking.Family;
import com.vailor.harvest.domain.cooking.Purpose;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * Lays the cookbook out: a contents page, then each chapter on as many pages as it needs, then a
 * page per dish. Names are links.
 */
public final class CookbookPages {
	private static final int CONTENTS_PAGE = 1;
	/** A page has 14 lines, and long names take two. */
	private static final int DISHES_PER_PAGE = 9;

	/** One page of a chapter. */
	private record Chapter(Family family, List<Dish> dishes, boolean goesOn) {
	}

	private final Cookbook book;
	private final List<Dish> dishes;
	private final List<Chapter> chapters = new ArrayList<>();

	/** @param dishes what can be made at all; the rest is not even hinted at */
	public CookbookPages(Cookbook book, List<Dish> dishes) {
		this.book = book;
		this.dishes = dishes;
		for (Family family : Family.values()) {
			List<Dish> all = of(family);
			for (int from = 0; from < all.size(); from += DISHES_PER_PAGE) {
				int to = Math.min(all.size(), from + DISHES_PER_PAGE);
				chapters.add(new Chapter(family, all.subList(from, to), to < all.size()));
			}
		}
	}

	public WrittenBookContent write() {
		List<Component> pages = new ArrayList<>();
		pages.add(contents());
		chapters.forEach(chapter -> pages.add(chapter(chapter)));
		dishes.forEach(dish -> pages.add(book.knows(dish.id()) ? recipe(dish) : hint(dish)));
		return new WrittenBookContent(Filterable.passThrough(""), "", 0,
				pages.stream().map(Filterable::passThrough).toList(), true);
	}

	private List<Dish> of(Family family) {
		return dishes.stream().filter(dish -> dish.family() == family).toList();
	}

	private int pageOf(Chapter chapter) {
		return CONTENTS_PAGE + 1 + chapters.indexOf(chapter);
	}

	private int pageOf(Dish dish) {
		return CONTENTS_PAGE + 1 + chapters.size() + dishes.indexOf(dish);
	}

	private Component contents() {
		MutableComponent page = heading(text("book.title"));
		Family last = null;
		for (Chapter chapter : chapters) {
			if (chapter.family() != last) {
				last = chapter.family();
				List<Dish> all = of(last);
				long known = all.stream().filter(dish -> book.knows(dish.id())).count();
				page.append("\n").append(link(name(last).append(" " + known + "/" + all.size()), pageOf(chapter)));
			}
		}
		return page;
	}

	private Component chapter(Chapter chapter) {
		MutableComponent page = heading(name(chapter.family()));
		for (Dish dish : chapter.dishes()) {
			Component entry = book.knows(dish.id()) ? name(dish) : text("book.unknown").withStyle(ChatFormatting.GRAY);
			page.append("\n").append(link(entry, pageOf(dish)));
		}
		page.append("\n").append(back(CONTENTS_PAGE));
		if (chapter.goesOn()) {
			page.append("   ").append(link(text("book.more").withStyle(ChatFormatting.DARK_GRAY), pageOf(chapter) + 1));
		}
		return page;
	}

	private Component recipe(Dish dish) {
		MutableComponent page = heading(name(dish)).append("\n")
				.append(Component.translatable("dish.vailor_harvest." + dish.id() + ".how"));
		if (dish.purpose() != Purpose.NONE) {
			page.append("\n\n").append(Component.translatable("purpose.vailor_harvest." + dish.purpose().name().toLowerCase(Locale.ROOT))
					.withStyle(ChatFormatting.DARK_GREEN));
		}
		return page.append("\n\n").append(backToChapter(dish));
	}

	private Component hint(Dish dish) {
		return heading(text("book.unknown")).append("\n")
				.append(Component.translatable("dish.vailor_harvest." + dish.id() + ".hint").withStyle(ChatFormatting.ITALIC))
				.append("\n\n").append(backToChapter(dish));
	}

	private Component backToChapter(Dish dish) {
		return back(pageOf(chapters.stream().filter(chapter -> chapter.dishes().contains(dish)).findFirst().orElseThrow()));
	}

	private static MutableComponent heading(MutableComponent title) {
		return Component.empty().append(title.withStyle(ChatFormatting.BOLD)).append("\n");
	}

	private static Component back(int page) {
		return link(text("book.back").withStyle(ChatFormatting.DARK_GRAY), page);
	}

	private static Component link(Component label, int page) {
		return Component.empty().append(label).withStyle(style -> style.withClickEvent(new ClickEvent.ChangePage(page)));
	}

	private static MutableComponent name(Family family) {
		return Component.translatable("family.vailor_harvest." + family.name().toLowerCase(Locale.ROOT));
	}

	private static MutableComponent name(Dish dish) {
		return Component.translatable((dish.isFeast() ? "block" : "item") + ".vailor_harvest." + dish.id());
	}

	private static MutableComponent text(String key) {
		return Component.translatable("vailor_harvest." + key);
	}
}
