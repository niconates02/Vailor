package com.vailor.kingdom.infrastructure.ui;

import com.vailor.kingdom.domain.realm.Decree;
import com.vailor.kingdom.domain.realm.Decrees;
import com.vailor.kingdom.domain.style.Grade;
import com.mojang.serialization.JavaOps;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.building.Shortfall;
import com.vailor.kingdom.domain.mind.Decision;
import com.vailor.kingdom.domain.person.Orders;
import com.vailor.kingdom.domain.person.Service;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Arrivals;
import com.vailor.kingdom.domain.realm.Defence;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.realm.Founding;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import com.vailor.kingdom.infrastructure.work.Repairs;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.Input;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.NoticeDialog;
import net.minecraft.server.dialog.action.Action;
import net.minecraft.server.dialog.action.CommandTemplate;
import net.minecraft.server.dialog.action.ParsedTemplate;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.dialog.input.NumberRangeInput;
import net.minecraft.server.dialog.input.TextInput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The few screens there are, all made of the game's own dialogs. Their buttons run {@link RealmCommand}. */
public final class Screens {
	/** The most of one thing a ruler can ask to have kept. */
	static final int MOST_KEPT = 4096;
	private static final int KEPT_BY_SLIDER = 256;
	private static final int GOODS_SHOWN = 16;
	private static final int MATERIALS_SHOWN = 8;
	private static final int LACKING_SHOWN = 4;
	private static final int FRIENDS_SHOWN = 3;
	/** Colours of cloth a realm can fly. */
	public static final List<String> COLOURS = List.of("red", "orange", "yellow", "green", "cyan", "blue", "purple", "white");
	private static final int WIDE = 200;
	private static final int HALF = 120;
	private static final int BODY_WIDTH = 240;

	private Screens() {
	}

	public static void nameRealm(ServerPlayer player, BlockPos hearth) {
		ScreenPayload.open(player, nameRealm(hearth));
	}

	static Dialog nameRealm(BlockPos hearth) {
		return new NoticeDialog(common(Texts.text("screen.name.title"), List.of(Texts.text("screen.name.body")), List.of(name(""))),
				button(Texts.text("screen.name.found"), new CommandTemplate(template("realm found " + at(hearth) + " $(name)"))));
	}

	public static void rename(ServerPlayer player, Town town) {
		ScreenPayload.open(player, new NoticeDialog(common(Texts.text("screen.rename.title"), List.of(), List.of(name(town.realm().name()))),
				button(CommonComponents.GUI_DONE, new CommandTemplate(template("realm rename $(name)")))));
	}

	private static Input name(String now) {
		return new Input("name", new TextInput(WIDE, Texts.text("screen.name.label"), true, now, Founding.LONGEST_NAME, Optional.empty()));
	}

	public static void realm(ServerPlayer player, Town town) {
		ScreenPayload.open(player, realm(town));
	}

	static Dialog realm(Town town) {
		Realm realm = town.realm();
		Arrivals.Town state = town.state();
		var body = new ArrayList<Component>();
		body.add(Texts.text("book.counts", state.population(), state.freeBeds(), state.meals()));
		if (state.population() > 0) {
			body.add(Texts.contentmentOfAll(town.contentment()));
		}
		List<Arrivals.Hindrance> hindrances = Arrivals.hindrances(realm, state, town.now());
		if (hindrances.isEmpty()) {
			body.add(Texts.text("book.newcomer_expected").withStyle(ChatFormatting.GREEN));
		}
		hindrances.forEach(hindrance -> body.add(Texts.hindrance(hindrance).withStyle(ChatFormatting.GOLD)));
		realm.buildings().stream().filter(building -> !building.isSound()).limit(LACKING_SHOWN)
				.forEach(building -> body.add(Texts.condition(building).getFirst().copy().withStyle(ChatFormatting.GOLD)));
		var buttons = new ArrayList<>(List.of(button(Texts.text("screen.realm.rename"), run("realm rename")),
				button(Texts.text("screen.realm.stores"), run("realm stores")),
				button(Texts.text("screen.realm.feast"), run("realm feast")),
				button(Texts.text("screen.realm.colour"), run("realm colour")),
				button(Texts.text("screen.realm.book"), run("realm book"))));
		if (realm.throne().isPresent()) {
			buttons.add(2, button(Texts.text("screen.realm.decrees"), run("realm decree")));
		}
		return choices(Component.literal(realm.name()), body, buttons, 1, CommonComponents.GUI_DONE);
	}

	public static void decrees(ServerPlayer player, Town town) {
		ScreenPayload.open(player, decrees(town));
	}

	static Dialog decrees(Town town) {
		var body = new ArrayList<Component>();
		body.add(Texts.text("screen.decrees.body", Decrees.MOST));
		var buttons = new ArrayList<ActionButton>();
		for (Decree decree : Decree.values()) {
			boolean stands = town.realm().decrees().standing().contains(decree);
			if (stands) {
				body.add(Texts.decree(decree).withStyle(ChatFormatting.GREEN).append(": ").append(Texts.aboutDecree(decree).withStyle(ChatFormatting.WHITE)));
			}
			buttons.add(new ActionButton(new CommonButtonData(Texts.text(stands ? "screen.decrees.repeal" : "screen.decrees.proclaim", Texts.decree(decree)),
					Optional.of(Texts.aboutDecree(decree)), WIDE), Optional.of(run("realm decree " + decree.key()))));
		}
		return choices(Texts.text("screen.decrees.title"), body, buttons, 1, CommonComponents.GUI_DONE);
	}

	public static void colour(ServerPlayer player) {
		List<ActionButton> buttons = COLOURS.stream().map(colour -> new ActionButton(
				new CommonButtonData(Component.translatable("color.minecraft." + colour), 95), Optional.of(run("realm colour " + colour)))).toList();
		ScreenPayload.open(player, choices(Texts.text("screen.colour.title"), List.of(Texts.text("screen.colour.body")), buttons, 2, CommonComponents.GUI_CANCEL));
	}

	// ---- Goods

	public static void stores(ServerPlayer player, Town town) {
		ScreenPayload.open(player, stores(town, player.level()));
	}

	static Dialog stores(Town town, ServerLevel level) {
		var body = new ArrayList<Component>();
		List<Goods.Line> goods = Goods.of(town, level);
		if (goods.isEmpty()) {
			body.add(Texts.text("book.no_goods"));
		}
		goods.stream().limit(GOODS_SHOWN).forEach(line -> body.add(line.text(false)));
		if (goods.size() > GOODS_SHOWN) {
			body.add(Texts.text("screen.stores.more", goods.size() - GOODS_SHOWN).withStyle(ChatFormatting.GRAY));
		}
		Goods.asked(town).forEach(ask -> body.add(ask.copy().withStyle(ChatFormatting.GOLD)));
		return choices(Texts.text("book.stores_heading"), body, List.of(button(Texts.text("screen.stores.keep"), run("realm keep"))), 1, CommonComponents.GUI_DONE);
	}

	/** Asks how many of what they hold in their hand should always be in store. */
	public static void keep(ServerPlayer player, Town town) {
		ItemStack held = player.getMainHandItem().is(KingdomContent.REALM_BOOK) ? player.getOffhandItem() : player.getMainHandItem();
		if (held.isEmpty()) {
			ScreenPayload.open(player, new NoticeDialog(common(Texts.text("screen.stores.keep"), List.of(Texts.text("keep.hold_one")), List.of()),
					button(CommonComponents.GUI_DONE, run("realm stores"))));
			return;
		}
		ScreenPayload.open(player, keep(town, held));
	}

	static Dialog keep(Town town, ItemStack item) {
		String id = Named.id(item.getItem());
		float now = Math.min(KEPT_BY_SLIDER, town.realm().keeps().getOrDefault(id, 32));
		var amount = new Input("amount", new NumberRangeInput(WIDE, Texts.text("screen.keep.amount"), "options.generic_value",
				new NumberRangeInput.RangeInfo(0, KEPT_BY_SLIDER, Optional.of(now), Optional.of(1F))));
		return new NoticeDialog(common(Texts.text("screen.keep.title", item.getItem().getDefaultInstance().getHoverName()),
				List.of(Texts.text("screen.keep.body")), List.of(amount)),
				button(CommonComponents.GUI_DONE, new CommandTemplate(template("realm keep " + id + " $(amount)"))));
	}

	// ---- Buildings

	public static void chooseKind(ServerPlayer player, BlockPos charter) {
		ScreenPayload.open(player, chooseKind(charter));
	}

	static Dialog chooseKind(BlockPos charter) {
		List<ActionButton> buttons = KingdomData.current().kinds().values().stream().map(kind -> new ActionButton(
				new CommonButtonData(Texts.kind(kind.id()), Optional.of(needs(kind)), WIDE),
				Optional.of(run("realm charter " + at(charter) + " " + kind.id())))).toList();
		return choices(Texts.text("screen.charter.title"), List.of(Texts.text("screen.charter.body")), buttons, 1, CommonComponents.GUI_CANCEL);
	}

	/** Everything a kind of building needs, as a list. */
	private static Component needs(BuildingKind kind) {
		var needs = Texts.text("screen.charter.needs");
		kind.requirements().forEach(requirement -> needs.append("\n- ").append(Texts.text("requirement." + requirement.what().key(),
				requirement.amount())));
		return Texts.about(kind.id()).append("\n").append(needs);
	}

	/** What a building lacks, pointing out where. */
	public static void building(ServerPlayer player, Town town, Building building) {
		for (Shortfall shortfall : building.survey().shortfalls()) {
			Pointers.show(player, shortfall.where());
		}
		if (building.isSound()) {
			Pointers.show(player, building.survey().beds());
		}
		ScreenPayload.open(player, building(town, player.level(), building));
	}

	/** What has fallen out of a building, and what it takes to put it back. */
	private static void damage(ServerLevel level, Building building, List<Component> body, List<ActionButton> buttons) {
		List<Spot> missing = Repairs.missing(level, building);
		if (missing.isEmpty()) {
			return;
		}
		body.add(Texts.text("screen.building.damaged", missing.size()).withStyle(ChatFormatting.GOLD));
		var list = Component.empty();
		Repairs.materials(building, missing).entrySet().stream().limit(MATERIALS_SHOWN).forEach(needed ->
				list.append(list.getSiblings().isEmpty() ? "" : ", ").append(Texts.text("goods.line", needed.getValue(), new ItemStack(needed.getKey()).getHoverName())));
		body.add(list);
		if (building.repairs().containsAll(missing)) {
			body.add(Texts.text("screen.building.being_repaired").withStyle(ChatFormatting.GREEN));
		} else {
			buttons.add(half(Texts.text("screen.building.repair"), run("realm repair " + building.id())));
		}
		buttons.add(half(Texts.text("screen.building.accept"), run("realm accept " + building.id())));
	}

	/** Three groups with a line between them: its state, how it is built, and whose it is. In one text, or the gaps would push the buttons out of sight. */
	static Dialog building(Town town, ServerLevel level, Building building) {
		var body = new ArrayList<Component>();
		var buttons = new ArrayList<ActionButton>();
		if (!building.survey().complete()) {
			body.add(Texts.text("screen.building.unfinished"));
		} else if (building.isSound()) {
			body.add(Texts.text("book.sound").withStyle(ChatFormatting.GREEN));
			if (!building.survey().beds().isEmpty()) {
				body.add(Texts.comfort(building));
			}
		} else {
			body.add(Texts.text("book.lacking").withStyle(ChatFormatting.GOLD));
			building.survey().shortfalls().forEach(missing -> body.add(Texts.shortfall(missing)));
			if (building.survey().shortfalls().stream().anyMatch(missing -> !missing.where().isEmpty())) {
				body.add(Texts.text("screen.building.look").withStyle(ChatFormatting.GRAY));
			}
		}
		damage(level, building, body, buttons);
		Grade.Judgement style = building.survey().style();
		if (style != null) {
			body.add(Component.empty());
			body.add(Texts.text("grade." + style.grade().key()));
			style.next().forEach(step -> body.add(Texts.text("grade.next." + step).withStyle(ChatFormatting.GRAY)));
		}
		var living = new ArrayList<Subject>();
		var working = new ArrayList<Subject>();
		for (Subject person : town.realm().subjects()) {
			if (person.bed() != null && person.bed().building().equals(building.id())) {
				living.add(person);
			} else if (person.job() != null && person.job().building().equals(building.id())) {
				working.add(person);
			}
		}
		if (!living.isEmpty() || !working.isEmpty()) {
			body.add(Component.empty());
		}
		if (!living.isEmpty()) {
			body.add(Texts.text("screen.building.living", Texts.people(town, living)));
		}
		if (!working.isEmpty()) {
			body.add(Texts.text("screen.building.working", Texts.people(town, working)));
		}
		List<Component> text = List.of(ComponentUtils.formatList(body, Component.literal("\n")));
		BuildingKind kind = KingdomData.current().kinds().get(building.kind());
		boolean herds = kind != null && kind.posts().stream().anyMatch(post -> post.work().way().equals("herd"));
		if (herds) {
			var animals = new Input("animals", new NumberRangeInput(WIDE, Texts.text("screen.herd.amount"), "options.generic_value",
					new NumberRangeInput.RangeInfo(2, 32, Optional.of((float) Math.min(32, building.herd())), Optional.of(1F))));
			return new NoticeDialog(common(Texts.kind(building.kind()), text, List.of(animals)),
					button(CommonComponents.GUI_DONE, new CommandTemplate(template("realm herd " + building.id() + " $(animals)"))));
		}
		return buttons.isEmpty() ? new NoticeDialog(common(Texts.kind(building.kind()), text, List.of()), NoticeDialog.DEFAULT_ACTION)
				: choices(Texts.kind(building.kind()), text, buttons, 2, CommonComponents.GUI_DONE);
	}

	// ---- People

	public static void person(ServerPlayer player, Town town, Settler settler, Subject person) {
		ScreenPayload.open(player, person(town, settler, person));
	}

	static Dialog person(Town town, Settler settler, Subject person) {
		Decision decision = settler.decision();
		var body = new ArrayList<Component>();
		body.add(Texts.doing(decision).append(" ").append(Texts.because(decision.because())));
		if (decision.notWorking() != null && decision.notWorking() != decision.because()) {
			body.add(Texts.text("screen.person.not_working", Texts.notWorking(decision.notWorking(), settler.snag())).withStyle(ChatFormatting.GRAY));
		}
		if (person.job() == null && !person.isExcused()) {
			body.add(whyNoPost(town).withStyle(ChatFormatting.GOLD));
		}
		if (town.postOf(person).filter(Post::fights).isPresent()) {
			Service service = person.service();
			body.add(Texts.text("screen.person.service", Texts.rank(person.rank()), service.watches(), service.beaten(), service.saved()));
		}
		body.add(Texts.contentment(town.contentment(person)));
		Texts.friends(town, person).stream().limit(FRIENDS_SHOWN).forEach(body::add);
		if (person.wish() != null) {
			body.add(Texts.text("screen.person.wish", Texts.wish(person.wish())).withStyle(ChatFormatting.AQUA));
		}
		Texts.quarrel(town, person).ifPresent(quarrel -> body.add(quarrel.copy().withStyle(ChatFormatting.GOLD)));
		String to = "realm person " + person.id() + " ";
		var buttons = new ArrayList<ActionButton>();
		if (person.orders() != Orders.FOLLOW) {
			buttons.add(button(Texts.text("screen.person.follow"), run(to + "follow")));
		}
		if (person.orders() != Orders.WAIT) {
			buttons.add(button(Texts.text("screen.person.wait"), run(to + "wait")));
		}
		if (person.orders() != Orders.NONE) {
			buttons.add(button(Texts.text("screen.person.home"), run(to + "home")));
		}
		for (Building building : town.realm().buildings()) {
			BuildingKind kind = KingdomData.current().kinds().get(building.kind());
			if (kind == null) {
				continue;
			}
			for (Post post : kind.posts()) {
				boolean theirs = person.job() != null && person.job().building().equals(building.id()) && person.job().post().equals(post.id());
				if (!theirs && town.realm().holders(building.id(), post.id()) < post.places()) {
					buttons.add(new ActionButton(new CommonButtonData(Texts.text("screen.person.post", Texts.aPost(post.id())),
							Optional.of(where(building.charter())), WIDE), Optional.of(run(to + "post " + building.id() + " " + post.id()))));
				}
			}
		}
		Defence defence = town.realm().defence();
		if (!defence.stops().isEmpty() && town.postOf(person).filter(post -> post.work().way().equals("patrol")).isPresent()) {
			int next = person.route();
			do {
				next = (next + 1) % (Defence.ROUTES + 1);
			} while (next != 0 && defence.route(next).isEmpty());
			Component now = person.route() == 0 ? Texts.text("screen.person.no_route") : Texts.text("screen.person.route", person.route());
			buttons.add(new ActionButton(new CommonButtonData(now, Optional.of(Texts.text("screen.person.route.about")), WIDE), Optional.of(run(to + "route " + next))));
		}
		if (!settler.arms().isEmpty()) {
			var list = Component.empty();
			settler.arms().forEach(thing -> list.append(list.getSiblings().isEmpty() ? "" : ", ").append(thing.getHoverName()));
			buttons.add(new ActionButton(new CommonButtonData(Texts.text("screen.person.disarm"), Optional.of(list), WIDE), Optional.of(run(to + "disarm"))));
		}
		if (person.job() != null) {
			buttons.add(button(Texts.text("screen.person.rest"), run(to + "rest")));
		}
		Component title = town.realm().lore().knows(person.id(), Lore.NAME) ? Component.literal(person.name().full()) : Texts.text("book.stranger");
		return choices(title, body, buttons, 1, CommonComponents.GUI_DONE);
	}

	/** What it would take to give someone work. */
	private static MutableComponent whyNoPost(Town town) {
		return town.closedToWorkers().map(place -> Texts.text("no_post.lacking", Texts.condition(place).getFirst())).orElseGet(() -> {
			boolean anywhere = town.realm().buildings().stream().map(place -> KingdomData.current().kinds().get(place.kind()))
					.anyMatch(kind -> kind != null && !kind.posts().isEmpty());
			return Texts.text(anywhere ? "no_post.all_taken" : "no_post.nowhere");
		});
	}

	private static Component where(Spot spot) {
		return Component.translatable("chat.coordinates", spot.x(), spot.y(), spot.z());
	}

	// ---- Parts

	/** @param close what the button that changes nothing says */
	private static Dialog choices(Component title, List<Component> body, List<ActionButton> buttons, int columns, Component close) {
		return new MultiActionDialog(common(title, body, List.of()), buttons,
				Optional.of(new ActionButton(new CommonButtonData(close, WIDE), Optional.empty())), columns);
	}

	/** Never pauses, because the town goes on while its ruler reads. */
	private static CommonDialogData common(Component title, List<Component> body, List<Input> inputs) {
		List<DialogBody> messages = body.stream().<DialogBody>map(text -> new PlainMessage(text, BODY_WIDTH)).toList();
		return new CommonDialogData(title, Optional.empty(), true, false, DialogAction.CLOSE, messages, inputs);
	}

	private static ActionButton button(Component label, Action action) {
		return new ActionButton(new CommonButtonData(label, WIDE), Optional.of(action));
	}

	/** For two side by side. */
	private static ActionButton half(Component label, Action action) {
		return new ActionButton(new CommonButtonData(label, HALF), Optional.of(action));
	}

	private static Action run(String command) {
		return new StaticAction(new ClickEvent.RunCommand(command));
	}

	private static ParsedTemplate template(String command) {
		return ParsedTemplate.CODEC.parse(JavaOps.INSTANCE, command).getOrThrow();
	}

	private static String at(BlockPos pos) {
		return pos.getX() + " " + pos.getY() + " " + pos.getZ();
	}
}
