package com.vailor.kingdom.infrastructure.ui;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Contentment;
import com.vailor.kingdom.domain.realm.Decree;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.domain.realm.Wish;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import com.vailor.kingdom.domain.work.Snag;
import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Shortfall;
import com.vailor.kingdom.domain.mind.Decision;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Bond;
import com.vailor.kingdom.domain.person.Rank;
import com.vailor.kingdom.domain.realm.Arrivals;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Every sentence the kingdom shows. The English is in the lang file, except what people say, which is data. */
public final class Texts {
	private static final double COSY_FROM = 0.65;
	private static final double PLAIN_FROM = 0.4;
	private static final int COUNTED_IN_WORDS = 6;

	private Texts() {
	}

	public static MutableComponent text(String key, Object... args) {
		return Component.translatable(KingdomMod.MOD_ID + "." + key, args);
	}

	/** Data packs can add kinds and posts. Without a translation their id is shown. */
	public static MutableComponent kind(String kind) {
		return Component.translatableWithFallback(KingdomMod.MOD_ID + ".kind." + kind, readable(kind));
	}

	/** Whether a building can be used, or else everything that is wrong with it, a line each. */
	public static List<Component> condition(Building building) {
		if (!building.survey().complete()) {
			return List.of(text("building.lacking", kind(building.kind()), text("screen.building.unfinished")));
		}
		return building.isSound() ? List.of(text("building.sound", kind(building.kind())))
				: building.survey().shortfalls().stream().<Component>map(missing -> text("building.lacking", kind(building.kind()), shortfall(missing))).toList();
	}

	public static MutableComponent rank(Rank rank) {
		return text("rank." + rank.key());
	}

	/** What a kind of building is for. */
	public static MutableComponent about(String kind) {
		return Component.translatableWithFallback(KingdomMod.MOD_ID + ".about." + kind, "");
	}

	public static MutableComponent post(String post) {
		return Component.translatableWithFallback(KingdomMod.MOD_ID + ".post." + post, readable(post));
	}

	/** With its article: an archer. */
	public static MutableComponent aPost(String post) {
		String name = readable(post);
		return Component.translatableWithFallback(KingdomMod.MOD_ID + ".a_post." + post, ("aeiou".indexOf(Character.toLowerCase(name.charAt(0))) < 0 ? "a " : "an ") + name);
	}

	public static MutableComponent trait(String trait) {
		return Component.translatableWithFallback(KingdomMod.MOD_ID + ".trait." + trait, readable(trait));
	}

	private static String readable(String id) {
		return id.substring(id.indexOf(':') + 1).replace('_', ' ');
	}

	public static MutableComponent shortfall(Shortfall shortfall) {
		return text("shortfall." + shortfall.key(), shortfall.needed(), shortfall.found());
	}

	public static MutableComponent hindrance(Arrivals.Hindrance hindrance) {
		return text("hindrance." + hindrance.key());
	}

	public static MutableComponent comfort(Building building) {
		double comfort = building.survey().comfort();
		return text("comfort." + (comfort >= COSY_FROM ? "cosy" : comfort >= PLAIN_FROM ? "plain" : "bare"));
	}

	public static MutableComponent doing(Decision decision) {
		return text("doing." + decision.activity().key());
	}

	public static MutableComponent because(Reason reason) {
		return text("because." + reason.key());
	}

	/** Why they are not at work, with what it is about where that is known. */
	public static MutableComponent notWorking(Reason reason, @Nullable Snag snag) {
		boolean known = snag != null && snag.why() == reason && !snag.what().isEmpty();
		return known && (reason == Reason.ENOUGH_MADE || reason == Reason.NO_MATERIALS || reason == Reason.NO_TOOL)
				? text("because." + reason.key() + ".what", snag.what()) : because(reason);
	}

	/** How someone is, and why: They are happy: a friend in Bram and a cosy home. */
	public static MutableComponent contentment(Contentment how) {
		return withReasons(text("mood." + how.level().key()), how, "mood.weighs", "");
	}

	public static MutableComponent contentmentOfAll(Contentment how) {
		return withReasons(text("town.mood." + how.level().key()), how, "town.mood.weighs", ".all");
	}

	/** What helps and what weighs are kept apart, and whichever explains it comes first. */
	private static MutableComponent withReasons(MutableComponent word, Contentment how, String weighs, String of) {
		Component helping = reasons(how.helping(), "mood.helps", "glad.", of), weighing = reasons(how.weighing(), weighs, "sorry.", of);
		return how.isGood() ? word.append(helping).append(weighing) : word.append(weighing).append(helping);
	}

	private static Component reasons(List<Contentment.Cause> causes, String sentence, String kind, String of) {
		return causes.isEmpty() ? Component.empty() : Component.literal(" ").append(text(sentence,
				ComponentUtils.formatList(causes.stream().<Component>map(cause -> text(kind + cause.reason().key() + of, cause.word())).toList(), Component.literal(", "))));
	}

	/** Those the ruler has met by name, and how many others: Bram, Ilse, three newcomers. */
	public static Component people(Town town, List<Subject> people) {
		Lore lore = town.realm().lore();
		var names = new ArrayList<Component>(people.stream().filter(person -> lore.knows(person.id(), Lore.NAME)).map(town::nameOf).toList());
		int others = people.size() - names.size();
		if (others > 0) {
			names.add(others <= COUNTED_IN_WORDS ? text("newcomers." + others) : text("newcomers.many", others));
		}
		return ComponentUtils.formatList(names, Component.literal(", "));
	}

	/** Who someone is friends with, and what came of it, as far as the ruler has found out. */
	public static List<Component> friends(Town town, Subject person) {
		return town.realm().subjects().stream().filter(other -> person.bonds().with(other.id()).isFriend() && town.realm().lore().knows(person.id(), Lore.friend(other.id())))
				.sorted(Comparator.comparingDouble((Subject other) -> person.bonds().with(other.id()).warmth()).reversed())
				.<Component>map(other -> text(person.bonds().with(other.id()).isClose() ? "friends.close" : "friends.with", town.nameOf(other),
						person.bonds().why(other.id()).map(deed -> text("deed." + deed.key())).orElseGet(() -> text("deed.somehow")))).toList();
	}

	public static MutableComponent decree(Decree decree) {
		return text("decree." + decree.key());
	}

	/** Its good and its bad side. */
	public static MutableComponent aboutDecree(Decree decree) {
		return text("decree." + decree.key() + ".about");
	}

	/** What someone has asked for: a window in their home. */
	public static MutableComponent wish(Wish wish) {
		Component what = switch (wish.kind()) {
			case FLOWER -> new ItemStack(Named.item(wish.what())).getHoverName();
			case BED -> Component.translatable("color.minecraft." + wish.what());
			case POST -> aPost(wish.what());
			default -> Component.literal(wish.what());
		};
		return text("wish." + wish.kind().key(), what);
	}

	/** Who someone has fallen out with. Everyone can see that. What about is known once they have told. */
	public static Optional<Component> quarrel(Town town, Subject person) {
		return town.realm().quarrels().of(person.id()).flatMap(quarrel -> town.realm().subject(quarrel.otherThan(person.id())).map(other ->
				quarrel.isHeardFrom(person.id()) || quarrel.isHeardFrom(other.id())
						? text("quarrel.over_" + (quarrel.one().equals(person.id()) ? "by_other." : "by_them.") + quarrel.over().key(), town.nameOf(other), quarrel.about())
						: text("quarrel.with", town.nameOf(other))));
	}

	public static MutableComponent bond(Bond bond) {
		return text("bond." + (bond.isFriend() ? "friend" : bond.isDisliked() ? "disliked" : bond.familiarity() < 0.3 ? "new" : "known"));
	}
}
