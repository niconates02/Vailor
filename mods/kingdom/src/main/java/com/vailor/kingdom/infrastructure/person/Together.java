package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Rapport;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.domain.realm.Quarrel;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.ui.Texts;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** What people go through with each other, and what it does to them. Only looked at when something happens. */
final class Together {
	private static final double SEES_COLLEAGUES_WITHIN = 10;
	private static final double MINDS_IDLERS_WITHIN = 24;
	private static final double RULER_NOTICES_WITHIN = 24;
	private static final int WORKS_WITH = 3;

	private Together() {
	}

	static Temper temper(Subject who) {
		return KingdomData.current().temperOf(who.personality());
	}

	/** Something good happened to both of them. */
	static void share(Town town, Settler one, Settler other, Deed deed, double much) {
		Subject a = one.subject().orElse(null), b = other.subject().orElse(null);
		if (a == null || b == null || a == b) {
			return;
		}
		double pace = much * Rapport.pace(a.personality(), b.personality());
		boolean news = a.bonds().happened(b.id(), deed, pace, temper(a)) | b.bonds().happened(a.id(), deed, pace, temper(b));
		if (news) {
			befriended(town, one, other);
		}
		town.changed();
	}

	/** From the day they both feel that way. */
	static void befriended(Town town, Settler one, Settler other) {
		Subject a = one.subject().orElseThrow(), b = other.subject().orElseThrow();
		if (!a.bonds().with(b.id()).isFriend() || !b.bonds().with(a.id()).isFriend()) {
			return;
		}
		one.sparkle();
		other.sparkle();
		one.say("new_friends", b);
		tellIfNear(town, one, Texts.text("new_friends", town.nameOf(a), town.nameOf(b)));
		if (rulerSees(town, one)) {
			town.realm().lore().learn(a.id(), Lore.friend(b.id()));
			town.realm().lore().learn(b.id(), Lore.friend(a.id()));
		}
	}

	static boolean rulerSees(Town town, Settler who) {
		ServerPlayer ruler = town.ruler();
		return ruler != null && ruler.level() == who.level() && ruler.distanceTo(who) < RULER_NOTICES_WITHIN;
	}

	static void tellIfNear(Town town, Settler who, Component news) {
		if (rulerSees(town, who)) {
			town.tell(news);
		}
	}

	// ---- Work

	/** After a good while at work: who is at it beside them, and who ought to be. */
	static void atWork(Town town, Settler who, Subject subject) {
		town.bodies().stream().filter(other -> other != who && other.level() == who.level() && other.decision().activity() == Activity.WORK
				&& other.distanceTo(who) < SEES_COLLEAGUES_WITHIN).sorted(Comparator.comparingDouble(who::distanceTo)).limit(WORKS_WITH)
				.forEach(other -> share(town, who, other, Deed.WORKED_TOGETHER, 1));
		town.bodies().stream().filter(other -> other != who && other.level() == who.level() && other.distanceTo(who) < MINDS_IDLERS_WITHIN
				&& other.decision().notWorking() == Reason.NOT_IN_THE_MOOD).forEach(other -> other.subject().ifPresent(idler -> {
					if (subject.job() != null && idler.job() != null && idler.job().building().equals(subject.job().building())) {
						town.realm().quarrels().resent(subject.id(), idler.id(), Deed.SLACKING, "", town.now());
					}
				}));
	}

	// ---- Quarrels

	static Optional<Quarrel> between(Town town, Settler one, Settler other) {
		return one.subjectId() == null || other.subjectId() == null ? Optional.empty() : town.realm().quarrels().between(one.subjectId(), other.subjectId());
	}

	static boolean isReady(Town town, Quarrel quarrel) {
		return quarrel.isReady(town.now(), town.realm().subject(quarrel.one()).map(who -> temper(who).grudge()).orElse(1.0));
	}

	/** Whether they would have a word with each other: always, unless they have fallen out and are not over it. */
	static boolean areSpeaking(Town town, Settler one, Settler other) {
		return between(town, one, other).filter(quarrel -> !isReady(town, quarrel)).isEmpty();
	}

	/** Who they would like to make up with, if they are around. */
	static Optional<Settler> toMakeUpWith(Town town, Subject subject) {
		return town.realm().quarrels().of(subject.id()).filter(quarrel -> isReady(town, quarrel)).flatMap(quarrel -> town.body(quarrel.otherThan(subject.id())));
	}

	static void fallOut(Town town, Settler one, Settler other, Quarrel quarrel) {
		Subject a = one.subject().orElseThrow(), b = other.subject().orElseThrow();
		boolean firstWronged = quarrel.one().equals(a.id());
		a.bonds().happened(b.id(), quarrel.over(), firstWronged ? 1 : 0.5, temper(a));
		b.bonds().happened(a.id(), quarrel.over(), firstWronged ? 0.5 : 1, temper(b));
		a.memories().add(Memory.Kind.QUARRELLED, b.id(), b.name().given(), town.now(), 1);
		b.memories().add(Memory.Kind.QUARRELLED, a.id(), a.name().given(), town.now(), 1);
		tellIfNear(town, one, Texts.text("quarrel.begun", town.nameOf(a), town.nameOf(b)));
		town.changed();
	}

	static void makeUp(Town town, Settler one, Settler other, Quarrel quarrel) {
		Subject a = one.subject().orElseThrow(), b = other.subject().orElseThrow();
		town.realm().quarrels().end(quarrel);
		share(town, one, other, Deed.MADE_UP, 1);
		a.memories().add(Memory.Kind.MADE_UP, b.id(), b.name().given(), town.now(), 1);
		b.memories().add(Memory.Kind.MADE_UP, a.id(), a.name().given(), town.now(), 1);
		one.sparkle();
		other.sparkle();
		tellIfNear(town, one, Texts.text("quarrel.over", town.nameOf(a), town.nameOf(b)));
		town.changed();
	}
}
