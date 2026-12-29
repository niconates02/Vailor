package com.vailor.kingdom.infrastructure.ui;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.mind.Decision;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Arrivals.Hindrance;
import com.vailor.kingdom.domain.realm.Arrivals;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.domain.work.Ledger;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * The pages of a realm book. A page fits 14 lines of about 19 letters, so each kind of page is kept
 * within that.
 */
public final class RealmBook {
	private static final int NAMES_PER_PAGE = 11;
	private static final int FRIENDS_SHOWN = 2;
	private static final int DEAD_PER_PAGE = 5;
	private static final int GOODS_PER_PAGE = 9;
	private static final int ASKED_SHOWN = 5;
	private static final int MADE_SHOWN = 4;
	private static final int SHORTFALLS_SHOWN = 3;
	private static final long DAY = 24000;

	private final Town town;
	private final Realm realm;
	private final List<Building> buildings;
	private final List<Subject> people;

	public RealmBook(Town town) {
		this.town = town;
		this.realm = town.realm();
		this.buildings = List.copyOf(realm.buildings());
		this.people = List.copyOf(realm.subjects());
	}

	public WrittenBookContent write() {
		String title = realm.name().length() > WrittenBookContent.TITLE_MAX_LENGTH
				? realm.name().substring(0, WrittenBookContent.TITLE_MAX_LENGTH) : realm.name();
		return new WrittenBookContent(Filterable.passThrough(title), realm.rulerName(), 0,
				pages().stream().map(Filterable::passThrough).toList(), true);
	}

	public List<Component> pages() {
		int buildingsAt = 2;
		int namesAt = buildingsAt + Math.max(1, buildings.size());
		int peopleAt = namesAt + Math.max(1, pagesFor(people.size(), NAMES_PER_PAGE));
		int departedAt = peopleAt + people.size();
		var pages = new ArrayList<Component>();
		int storesAt = departedAt + pagesFor(realm.departed().size(), DEAD_PER_PAGE);
		pages.add(summary(buildingsAt, namesAt, departedAt, storesAt));
		if (buildings.isEmpty()) {
			pages.add(Texts.text("book.no_buildings"));
		}
		buildings.forEach(building -> pages.add(building(building)));
		names(pages, peopleAt);
		people.forEach(person -> pages.add(person(person, namesAt)));
		departed(pages);
		stores(pages);
		return pages;
	}

	private static int pagesFor(int entries, int each) {
		return (entries + each - 1) / each;
	}

	private Component summary(int buildingsAt, int namesAt, int departedAt, int storesAt) {
		Arrivals.Town state = town.state();
		var page = heading(Component.literal(realm.name()));
		line(page, Texts.text("book.ruled_by", realm.rulerName()).withStyle(ChatFormatting.DARK_GRAY));
		line(page, Component.empty());
		line(page, Texts.text("book.counts", state.population(), state.freeBeds(), state.meals()));
		if (state.population() > 0) {
			line(page, Texts.text("town.mood." + state.feeling().key()));
		}
		line(page, Component.empty());
		List<Hindrance> hindrances = Arrivals.hindrances(realm, state, town.now());
		line(page, hindrances.isEmpty() ? Texts.text("book.newcomer_expected").withStyle(ChatFormatting.DARK_GREEN)
				: Texts.hindrance(hindrances.getFirst()).withStyle(ChatFormatting.DARK_RED));
		line(page, Component.empty());
		line(page, link(Texts.text("book.buildings"), buildingsAt));
		line(page, link(Texts.text("book.people"), namesAt));
		line(page, link(Texts.text("book.stores"), storesAt));
		if (!realm.departed().isEmpty()) {
			line(page, link(Texts.text("book.departed"), departedAt));
		}
		return page;
	}

	private Component building(Building building) {
		var page = heading(Texts.kind(building.kind()));
		line(page, building.isSound() ? Texts.text("book.sound").withStyle(ChatFormatting.DARK_GREEN)
				: Texts.text("book.lacking").withStyle(ChatFormatting.DARK_RED));
		building.survey().shortfalls().stream().limit(SHORTFALLS_SHOWN).forEach(missing -> line(page, Texts.shortfall(missing)));
		if (building.isSound() && !building.survey().beds().isEmpty()) {
			line(page, Texts.comfort(building));
		}
		if (!building.survey().storage().isEmpty()) {
			line(page, Texts.text("book.meals", building.meals()));
		}
		line(page, Component.empty());
		List<Subject> living = people.stream().filter(person -> person.bed() != null && person.bed().building().equals(building.id())).toList();
		List<Subject> working = people.stream().filter(person -> !living.contains(person) && person.job() != null && person.job().building().equals(building.id())).toList();
		if (!living.isEmpty()) {
			line(page, Texts.text("screen.building.living", Texts.people(town, living)));
		}
		if (!working.isEmpty()) {
			line(page, Texts.text("screen.building.working", Texts.people(town, working)));
		}
		return page;
	}

	private void names(List<Component> pages, int peopleAt) {
		if (people.isEmpty()) {
			pages.add(Texts.text("book.nobody"));
			return;
		}
		for (int first = 0; first < people.size(); first += NAMES_PER_PAGE) {
			var page = heading(Texts.text("book.people_heading"));
			for (int i = first; i < Math.min(people.size(), first + NAMES_PER_PAGE); i++) {
				line(page, link(town.nameOf(people.get(i)).copy(), peopleAt + i));
			}
			pages.add(page);
		}
	}

	/** Only what the ruler has found out. */
	private Component person(Subject person, int back) {
		Lore lore = realm.lore();
		boolean known = lore.knows(person.id(), Lore.NAME);
		var page = heading(known ? Component.literal(person.name().full()) : Texts.text("book.stranger"));
		line(page, person.job() == null ? Texts.text("book.no_post") : town.postOf(person).filter(Post::fights).isPresent() ? Texts.text("book.rank", Texts.post(person.job().post()), Texts.rank(person.rank())) : Texts.post(person.job().post()));
		Optional<Settler> body = town.body(person.id());
		if (person.isDown()) {
			line(page, Texts.text("book.down").withStyle(ChatFormatting.DARK_RED));
		} else if (body.isPresent()) {
			Decision decision = body.get().decision();
			line(page, Texts.doing(decision).append(" ").append(Texts.because(decision.because())).withStyle(ChatFormatting.DARK_GRAY));
		} else {
			line(page, Texts.text("book.far_away").withStyle(ChatFormatting.DARK_GRAY));
		}
		line(page, Texts.contentment(town.contentment(person)));
		if (!known) {
			line(page, Component.empty());
			line(page, Texts.text("book.talk_to_them").withStyle(ChatFormatting.ITALIC));
		} else {
			line(page, Texts.bond(person.bonds().with(realm.ruler())));
			line(page, Component.empty());
			facts(page, person, lore);
			Texts.friends(town, person).stream().limit(FRIENDS_SHOWN).forEach(friend -> line(page, Component.literal("- ").append(friend)));
		}
		line(page, link(Texts.text("book.back"), back));
		return page;
	}

	private static void facts(MutableComponent page, Subject person, Lore lore) {
		int hidden = 0;
		for (String trait : person.personality().traits()) {
			if (lore.knows(person.id(), Lore.trait(trait))) {
				line(page, Component.literal("- ").append(Texts.trait(trait)));
			} else {
				hidden++;
			}
		}
		if (lore.knows(person.id(), Lore.LIKES)) {
			line(page, Component.literal("- ").append(Texts.text("likes", Texts.text("taste." + person.personality().likes()))));
		}
		if (lore.knows(person.id(), Lore.DISLIKES)) {
			line(page, Component.literal("- ").append(Texts.text("dislikes", Texts.text("taste." + person.personality().dislikes()))));
		}
		if (hidden > 0) {
			line(page, Texts.text("book.more_to_learn").withStyle(ChatFormatting.ITALIC));
		}
	}

	private void departed(List<Component> pages) {
		List<Realm.Departed> dead = realm.departed();
		for (int first = 0; first < dead.size(); first += DEAD_PER_PAGE) {
			var page = heading(Texts.text("book.departed_heading"));
			for (Realm.Departed one : dead.subList(first, Math.min(dead.size(), first + DEAD_PER_PAGE))) {
				line(page, Component.literal(one.name()));
				line(page, Texts.text("book.days_here", Math.max(1, (one.diedAt() - one.arrivedAt()) / DAY)).withStyle(ChatFormatting.DARK_GRAY));
			}
			pages.add(page);
		}
	}

	/** What is there and what is lacking, and on the page after that who asks for what and what was done yesterday. */
	private void stores(List<Component> pages) {
		ServerLevel level = town.level();
		List<Goods.Line> goods = level == null ? List.of() : Goods.of(town, level);
		if (goods.isEmpty()) {
			pages.add(heading(Texts.text("book.stores_heading")).append("\n").append(Texts.text("book.no_goods")));
		}
		for (int first = 0; first < goods.size(); first += GOODS_PER_PAGE) {
			var page = heading(Texts.text("book.stores_heading"));
			goods.subList(first, Math.min(goods.size(), first + GOODS_PER_PAGE)).forEach(line -> line(page, line.text(true)));
			pages.add(page);
		}
		List<Component> asked = Goods.asked(town);
		if (!asked.isEmpty()) {
			var page = heading(Texts.text("book.asked_heading"));
			asked.stream().limit(ASKED_SHOWN).forEach(ask -> line(page, ask));
			pages.add(page);
		}
		Ledger.Day yesterday = realm.ledger().yesterday();
		if (!yesterday.made().isEmpty() || !yesterday.used().isEmpty()) {
			var page = heading(Texts.text("book.yesterday_heading"));
			most(page, "book.made", yesterday.made());
			most(page, "book.used", yesterday.used());
			pages.add(page);
		}
	}

	private static void most(MutableComponent page, String title, Map<String, Integer> goods) {
		if (goods.isEmpty()) {
			return;
		}
		line(page, Texts.text(title).withStyle(ChatFormatting.DARK_GRAY));
		goods.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(MADE_SHOWN)
				.forEach(entry -> line(page, new Goods.Line(entry.getKey(), entry.getValue(), 0).text(true)));
	}

	private static MutableComponent heading(MutableComponent text) {
		return Component.empty().append(text.withStyle(ChatFormatting.BOLD, ChatFormatting.DARK_BLUE));
	}

	private static void line(MutableComponent page, Component text) {
		page.append("\n").append(text);
	}

	private static MutableComponent link(MutableComponent text, int page) {
		return Component.literal("> ").append(text).withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_AQUA)
				.withClickEvent(new ClickEvent.ChangePage(page)));
	}
}
