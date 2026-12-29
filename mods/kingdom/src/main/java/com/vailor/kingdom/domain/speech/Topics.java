package com.vailor.kingdom.domain.speech;

import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.mind.Situation;
import com.vailor.kingdom.domain.person.Bond;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Rank;
import com.vailor.kingdom.domain.person.Subject;
import java.util.UUID;

/** Turns a person's situation into the facts their lines are chosen by. */
public final class Topics {
	/** Memories weaker than this are not brought up. */
	private static final double WORTH_TELLING = 0.12;

	private Topics() {
	}

	public static Facts of(Subject speaker, Situation now, Activity doing, UUID ruler, String rulerName, String realm) {
		var facts = new Facts();
		speaker.personality().traits().forEach(trait -> facts.add("trait." + trait));
		facts.add("voice." + speaker.personality().voice()).add("age." + Looks.name(speaker.looks().age()));
		facts.add("likes." + speaker.personality().likes()).add("dislikes." + speaker.personality().dislikes());
		facts.add("doing." + doing.key());
		facts.add("post." + (now.post() == null ? "none" : now.post().id()));
		facts.add("post.lacking", now.post() != null && !now.workplaceSound());
		if (now.post() != null) {
			facts.add("guards", now.post().fights()).add("rank." + speaker.rank().key(), now.post().fights());
			facts.add("skill.new", now.skill() < 0.15).add("skill.good", now.skill() > 0.5);
		}
		var needs = now.needs();
		facts.add("hungry", needs.food() < 0.35).add("starving", needs.food() < 0.1).add("well_fed", needs.food() > 0.8);
		facts.add("tired", needs.rest() < 0.35).add("rested", needs.rest() > 0.8);
		facts.add("lonely", needs.company() < 0.3).add("frightened", needs.safety() < 0.5);
		facts.add("happy", now.spirits() > 0.4).add("unhappy", now.spirits() < -0.15);
		facts.add("raining", now.raining()).add("dry", !now.raining());
		facts.add("night", now.isNight()).add("day", !now.isNight());
		facts.add("morning", now.hour() >= 5.5 && now.hour() < 11).add("evening", now.hour() >= 17 && now.hour() < 21);
		facts.add("no_food", !now.food()).add("no_bed", !now.home()).add("has_bed", now.home());
		facts.add("away", !now.onLand()).add("hurt", now.health() < 0.6).add("grieving", now.grief() > 0.3);
		facts.add("following", doing == Activity.FOLLOW);
		facts.word("realm", realm).word("ruler", rulerName);
		if (now.snag() != null) {
			facts.add("snag." + now.snag().why().key()).word("lack", now.snag().what());
		}
		addMemories(speaker, facts);
		addBond(facts, "ruler", speaker.bonds().with(ruler));
		return facts;
	}

	private static void addMemories(Subject speaker, Facts facts) {
		for (Memory.Kind kind : Memory.Kind.values()) {
			speaker.memories().strongest(kind).filter(memory -> memory.strength() >= WORTH_TELLING).ifPresent(memory -> {
				facts.add("memory." + kind.key());
				facts.word(kind.key(), memory.detail());
				facts.add("alarm.nothing", kind == Memory.Kind.ALARM && memory.detail().isEmpty());
				facts.add("alarm.something", kind == Memory.Kind.ALARM && !memory.detail().isEmpty());
			});
		}
	}

	/** Facts about how the speaker feels about someone, such as {@code ruler.friend}. */
	private static void addBond(Facts facts, String who, Bond bond) {
		facts.add(who + ".friend", bond.isFriend()).add(who + ".disliked", bond.isDisliked());
		facts.add(who + ".new", bond.familiarity() < 0.3).add(who + ".known", bond.familiarity() >= 0.3);
	}

	/** Adds who is on their mind. */
	public static Facts with(Facts facts, Subject speaker, Ties ties) {
		ties.add(facts, speaker);
		return facts;
	}

	/** Adds what matters when talking to another person of the realm. */
	public static Facts with(Facts facts, Subject speaker, Subject listener) {
		addBond(facts, "other", speaker.bonds().with(listener.id()));
		facts.add("other.close", speaker.bonds().with(listener.id()).isClose());
		speaker.bonds().why(listener.id()).ifPresent(deed -> facts.add("other.for." + deed.key()));
		facts.add("other.grieving", listener.memories().grief() > 0.3);
		if (listener.job() != null) {
			facts.add("other.post." + listener.job().post());
			facts.add("other.rank." + listener.rank().key(), listener.rank() != Rank.RECRUIT);
		}
		return facts.word("other", listener.name().given());
	}
}
