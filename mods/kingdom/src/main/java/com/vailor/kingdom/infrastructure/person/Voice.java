package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.domain.mind.Situation;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Decree;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.domain.realm.Wish;
import com.vailor.kingdom.domain.speech.Facts;
import com.vailor.kingdom.domain.speech.Line;
import com.vailor.kingdom.domain.speech.Ties;
import com.vailor.kingdom.domain.speech.Topics;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.ui.Texts;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** What someone says, and what a ruler who hears it learns from it. */
final class Voice {
	/** Remarks that wait, or go unsaid, while someone near is speaking. Anything else is an answer and is said at once. */
	private static final Set<String> WAITS_ITS_TURN = Set.of("chat_open", "chat_reply", "quarrel_open", "quarrel_reply", "make_up_open", "make_up_reply",
			"mediate_open", "mediate_reply", "arrival", "on_the_way", "grief", "lacking", "store_full",
			"tool_broke", "fine_work", "fight", "flee", "feast_wait", "feast_dance");
	private static final double DROWNED_OUT_WITHIN = 10;
	private static final int REMEMBERED = 6;
	private static final double HEARD_WITHIN = 10;
	private static final int SHOWN_FOR = 70;

	private final Settler who;
	private final Deque<String> recent = new ArrayDeque<>();
	private int until;

	Voice(Settler who) {
		this.who = who;
	}

	void tick() {
		if (until > 0 && who.tickCount >= until) {
			until = 0;
			who.showSpeech(null);
		}
	}

	boolean isSpeaking() {
		return until > 0;
	}

	/** Whether nobody near is speaking. */
	boolean hasQuiet(Town town) {
		return speakersNear(town).isEmpty();
	}

	private List<Settler> speakersNear(Town town) {
		return town.bodies().stream().filter(other -> other != who && other.level() == who.level() && other.isSpeaking()
				&& other.distanceTo(who) < DROWNED_OUT_WITHIN).toList();
	}

	void fallSilent() {
		until = 0;
		who.showSpeech(null);
	}

	private @Nullable Wish thanksFor;

	void thank(Town town, Subject subject, Wish wish) {
		thanksFor = wish;
		say("wish_granted", town, subject, null);
		thanksFor = null;
	}

	/** Says something fitting. @return whether there was anything to say, and quiet to say it in */
	boolean say(String occasion, Town town, Subject subject, @Nullable Subject listener) {
		Situation situation = who.situation();
		boolean waits = WAITS_ITS_TURN.contains(occasion);
		if (situation == null || waits && !hasQuiet(town)) {
			return false;
		}
		Facts facts = Topics.of(subject, situation, who.decision().activity(), town.realm().ruler(), town.realm().rulerName(), town.realm().name());
		town.realm().homeOf(subject).map(home -> home.survey().style()).ifPresent(style -> facts.add("home." + style.grade().key()));
		Arrays.stream(Decree.values()).filter(town.realm()::inForce).forEach(decree -> facts.add("decree." + decree.key()));
		Wish wish = thanksFor == null ? subject.wish() : thanksFor;
		if (wish != null) {
			facts.add("wish." + wish.kind().key()).word("wish", Wishing.word(wish));
		}
		if (listener != null) {
			Topics.with(facts, subject, listener);
			town.realm().quarrels().of(listener.id()).flatMap(quarrel -> town.realm().subject(quarrel.otherThan(listener.id()))).filter(rival -> rival != subject)
					.ifPresent(rival -> facts.word("quarrels_with", rival.name().given()));
		}
		Ties ties = Ties.of(town.realm(), subject, who.random());
		Topics.with(facts, subject, ties);
		Optional<Line> line = KingdomData.current().phrases().choose(occasion, facts, recent, who.random());
		line.ifPresent(chosen -> {
			recent.add(chosen.id());
			if (recent.size() > REMEMBERED) {
				recent.remove();
			}
			if (!waits) {
				speakersNear(town).forEach(Settler::fallSilent);
			}
			speak(component(chosen, facts));
			hear(town, subject, chosen, ties);
		});
		return line.isPresent();
	}

	/** Translators can replace a line by its id. Without that the English from the data is shown. */
	private static Component component(Line line, Facts facts) {
		Object[] words = line.slots().stream().map(slot -> facts.words().getOrDefault(slot, "")).toArray();
		return Component.translatableWithFallback(KingdomMod.MOD_ID + ".speech." + line.id(), line.template(), words);
	}

	void speak(Component text) {
		until = who.tickCount + SHOWN_FOR + text.getString().length();
		who.showSpeech(text);
		who.murmur();
	}

	private void hear(Town town, Subject subject, Line line, Ties ties) {
		ServerPlayer ruler = town.ruler();
		if (ruler == null || ruler.level() != who.level() || ruler.distanceTo(who) > HEARD_WITHIN) {
			return;
		}
		line.reveals().forEach(fact -> learn(town, ruler, subject, fact));
		if (ties.friend() != null && line.slots().contains("friend") && town.realm().lore().learn(subject.id(), Lore.friend(ties.friend().id()))) {
			town.changed();
			ruler.sendSystemMessage(Texts.text("learned.friend", town.nameOf(subject), town.nameOf(ties.friend())), true);
		}
	}

	/** Writes something down about someone, and tells the ruler if it was news. */
	static void learn(Town town, ServerPlayer ruler, Subject subject, String fact) {
		if (!town.realm().lore().learn(subject.id(), fact)) {
			return;
		}
		town.changed();
		Component name = town.realm().lore().knows(subject.id(), Lore.NAME) ? town.nameOf(subject) : Texts.text("a_newcomer");
		Component news = fact.equals(Lore.NAME) ? Texts.text("learned.name", subject.name().full())
				: fact.equals(Lore.LIKES) ? Texts.text("learned.likes", name, Texts.text("taste." + subject.personality().likes()))
				: fact.equals(Lore.DISLIKES) ? Texts.text("learned.dislikes", name, Texts.text("taste." + subject.personality().dislikes()))
				: Texts.text("learned.trait", name, Texts.trait(fact.substring(Lore.TRAIT.length())));
		ruler.sendSystemMessage(news, true);
	}
}
