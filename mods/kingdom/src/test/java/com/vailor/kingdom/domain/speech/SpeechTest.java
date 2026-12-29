package com.vailor.kingdom.domain.speech;

import com.vailor.kingdom.domain.realm.Decree;
import com.vailor.kingdom.domain.realm.Wish;
import com.vailor.kingdom.domain.style.Grade;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Service;
import com.vailor.kingdom.domain.work.Snag;
import java.util.ArrayList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.TestData;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.mind.Situation;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.PersonName;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Quarrel;
import com.vailor.kingdom.domain.realm.Quarrels;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SpeechTest {
	private static final Phrasebook PHRASES = TestData.DATA.phrases();
	private static final UUID RULER = new UUID(5, 5);
	private static final List<String> VOICES = List.of("plain", "warm", "gruff", "grand", "shy");

	private static final List<String> WORKERS = TestData.DATA.kinds().values().stream().flatMap(kind -> kind.posts().stream()).map(Post::id).toList();
	private static final List<Reason> SNAGS = List.of(Reason.NO_TOOL, Reason.NO_MATERIALS, Reason.NO_STATION, Reason.STORE_FULL);

	private static Subject someone(Random random) {
		return TestData.DATA.settlers().orElseThrow().create(random, List.of(), 0);
	}

	@Test
	void thereAreManyLinesAndEachDependsOnSomethingReal() {
		assertTrue(PHRASES.lines().size() >= 150, "only " + PHRASES.lines().size());
		for (Line line : PHRASES.lines()) {
			assertTrue(line.when().size() >= 2, line.id() + " is always true: " + line.text());
		}
		assertEquals(PHRASES.lines().size(), PHRASES.lines().stream().map(Line::text).distinct().count(), "a line is written twice");
	}

	/** Tries every kind of person in every kind of situation. A line nobody can ever say has a mistake in its conditions. */
	@Test
	void everyLineCanBeSaidByTheRightPersonAtTheRightTime() {
		var random = new Random(12);
		Set<String> unsaid = new HashSet<>();
		PHRASES.lines().forEach(line -> unsaid.add(line.id()));
		List<Post> posts = new ArrayList<>(List.of(TestData.DATA.kinds().get("farm").posts().getFirst()));
		TestData.DATA.kinds().values().stream().flatMap(kind -> kind.posts().stream()).filter(Post::fights).forEach(posts::add);
		posts.add(null);
		for (int i = 0; i < 60000 && !unsaid.isEmpty(); i++) {
			Subject speaker = someone(random, i);
			for (Memory.Kind kind : Memory.Kind.values()) {
				if (random.nextInt(3) == 0) {
					speaker.memories().add(kind, new UUID(1, 1), random.nextInt(4) == 0 ? "" : "somewhere", 0, random.nextDouble());
				}
			}
			speaker.served(new Service(random.nextInt(16), random.nextInt(40), 0, 0, 0));
			int meetings = random.nextInt(12);
			double warmth = random.nextDouble() * 0.4 - 0.2;
			Subject other = someone(random, i + 1);
			for (int m = 0; m < meetings; m++) {
				speaker.bonds().met(RULER, warmth, TestData.temper());
				speaker.bonds().met(other.id(), warmth, TestData.temper());
			}
			if (random.nextBoolean()) {
				other.takeUp(new Subject.Job(new UUID(1, 2), WORKERS.get(random.nextInt(WORKERS.size())), false));
				other.served(new Service(random.nextInt(16), random.nextInt(40), 0, 0, 0));
				other.memories().add(Memory.Kind.LOSS, new UUID(1, 3), "Bram", 0, 1);
			}
			Situation now = Situation.at(random.nextDouble() * 24).needs(needs(random)).raining(random.nextBoolean())
					.post(posts.get(random.nextInt(posts.size())), random.nextInt(4) != 0, random.nextDouble()).home(random.nextInt(3) != 0)
					.food(random.nextInt(3) != 0).health(random.nextDouble()).onLand(random.nextBoolean()).grief(speaker.memories().grief()).spirits(random.nextDouble() * 2 - 1)
					.snag(new Snag(SNAGS.get(random.nextInt(SNAGS.size())), "an axe")).build();
			Activity doing = Activity.values()[random.nextInt(Activity.values().length)];
			Subject third = someone(random, i + 2);
			Realm realm = town(random, speaker, other, third);
			Facts facts = Topics.with(Topics.with(Topics.of(speaker, now, doing, RULER, "Nic", "Ashford"), speaker, other), speaker, Ties.of(realm, speaker, random));
			facts.add("wish." + Wish.Kind.values()[random.nextInt(Wish.Kind.values().length)].key()).word("wish", "poppy");
			facts.add("decree." + Decree.values()[random.nextInt(Decree.values().length)].key());
			realm.quarrels().of(other.id()).filter(quarrel -> !quarrel.has(speaker.id())).ifPresent(quarrel -> facts.word("quarrels_with", "Wyn"));
			facts.add("home." + Grade.values()[random.nextInt(Grade.values().length)].key(), now.home());
			for (Line line : PHRASES.lines()) {
				facts.add(line.when().getFirst());
				if (line.isTrue(facts)) {
					unsaid.remove(line.id());
					assertFalse(line.said(facts).contains("{") || line.said(facts).contains("?}"), line.said(facts));
				}
			}
		}
		assertEquals(Set.of(), unsaid);
	}

	/** Three people with a history, two of whom may have fallen out. */
	private static Realm town(Random random, Subject speaker, Subject other, Subject third) {
		Realm realm = Realm.found(RULER, "Nic", "Ashford", "blue", "minecraft:overworld", new Spot(0, 0, 0), 0);
		List.of(speaker, other, third).forEach(realm::welcome);
		Deed[] deeds = Deed.values();
		for (Subject known : List.of(other, third)) {
			Deed deed = deeds[random.nextInt(deeds.length)];
			for (int i = random.nextInt(14); i > 0 && !deed.isGrievance(); i--) {
				speaker.bonds().happened(known.id(), deed, deed == Deed.GOOD_TALK ? 0 : 1, TestData.temper());
				speaker.bonds().met(known.id(), 0.05, TestData.temper());
				speaker.bonds().remember(known.id(), deed, 0.05);
			}
			if (random.nextBoolean()) {
				known.moveInto(new Subject.Bed(new UUID(8, 8), new Spot(random.nextInt(9), 0, 0)));
				speaker.moveInto(new Subject.Bed(new UUID(8, 8), new Spot(random.nextInt(9), 0, 1)));
			}
		}
		Subject one = random.nextBoolean() ? speaker : third;
		Deed over = List.of(Deed.LEFT_BEHIND, Deed.LAST_MEAL, Deed.TASTE, Deed.SLACKING).get(random.nextInt(4));
		boolean turned = random.nextBoolean();
		return random.nextInt(4) == 0 ? realm : realm.withQuarrels(new Quarrels(List.of(
				new Quarrel(turned ? one.id() : other.id(), turned ? other.id() : one.id(), over, over == Deed.TASTE ? "cooked cod" : "", 0, 0, false))));
	}

	/** Without looking for someone unlike everyone else, which would be slow this many times. */
	private static Subject someone(Random random, int number) {
		String[] traits = TestData.DATA.traits().keySet().toArray(String[]::new);
		List<String> tastes = KingdomData.TASTES;
		int likes = random.nextInt(tastes.size());
		return new Subject(new UUID(3, number), new PersonName("Edda", "Fenn"), Looks.random(random, Looks.Style.FEMININE),
				new Personality(List.of(traits[random.nextInt(traits.length)], traits[random.nextInt(traits.length)]),
						VOICES.get(random.nextInt(VOICES.size())), tastes.get(likes), tastes.get((likes + 1) % tastes.size()), 1), 0);
	}

	private static Needs needs(Random random) {
		return random.nextBoolean() ? new Needs(1, 1, 0.9, 1, 0.9)
				: new Needs(random.nextDouble(), random.nextDouble(), random.nextDouble(), random.nextDouble(), random.nextDouble());
	}

	@Test
	void conditionsNameTraitsVoicesAndTastesThatExist() {
		for (Line line : PHRASES.lines()) {
			for (String condition : line.when()) {
				String fact = condition.replace("!", "");
				String name = fact.substring(fact.indexOf('.') + 1);
				if (fact.startsWith("trait.")) {
					assertTrue(TestData.DATA.traits().containsKey(name), line.id() + " needs the unknown trait " + name);
				} else if (fact.startsWith("voice.")) {
					assertTrue(VOICES.contains(name), line.id() + " needs the unknown voice " + name);
				} else if (fact.startsWith("likes.") || fact.startsWith("dislikes.")) {
					assertTrue(KingdomData.TASTES.contains(name), line.id() + " needs the unknown taste " + name);
				}
			}
		}
	}

	@Test
	void everyTraitAndTasteCanBeLearnedByTalking() {
		Set<String> revealed = new HashSet<>();
		PHRASES.lines().stream().filter(line -> line.when().contains("greeting")).forEach(line -> revealed.addAll(line.reveals()));
		for (String trait : TestData.DATA.traits().keySet()) {
			assertTrue(revealed.contains("trait." + trait), trait + " is never given away");
		}
		assertTrue(revealed.containsAll(Set.of("likes", "dislikes")));
	}

	/** Whatever someone is like, there is always an answer for the things a player does to them. */
	@Test
	void nobodyIsLostForWords() {
		var random = new Random(3);
		for (String voice : VOICES) {
			for (String occasion : List.of("greeting", "fed", "treated", "disliked_food", "armed", "follow", "wait", "go_home", "rescued", "downed",
					"flee", "arrival", "chat_open", "chat_reply", "stranger", "struck", "lacking", "store_full", "tool_broke",
					"fine_work", "cannot_reach", "new_friends", "quarrel_open", "quarrel_reply", "quarrel_told", "make_up_open", "make_up_reply", "wish_granted",
					"mediate_open", "mediate_reply")) {
				var dull = new Subject(new UUID(4, 4), new PersonName("Edda", ""), Looks.PLAIN,
						new Personality(List.of(), voice, "bread", "fish", 1), 0);
				Facts facts = Topics.of(dull, Situation.at(12).snag(new Snag(Reason.NO_TOOL, "an axe")).build(), Activity.WANDER, RULER, "Nic", "Ashford").word("other", "Bram")
						.word("rival", "Bram").word("quarrels_with", "Wyn");
				facts.add("other.new");
				assertTrue(PHRASES.choose(occasion, facts, List.of(), random).isPresent(), "a " + voice + " person says nothing on " + occasion);
			}
		}
	}

	@Test
	void linesAreNotRepeatedSoon() {
		var random = new Random(6);
		Facts facts = Topics.of(someone(random), Situation.at(9).build(), Activity.WANDER, RULER, "Nic", "Ashford");
		var recent = new ArrayDeque<String>();
		for (int i = 0; i < 60; i++) {
			String said = PHRASES.choose("greeting", facts, recent, random).orElseThrow().id();
			assertFalse(recent.contains(said), "said again too soon");
			recent.add(said);
			if (recent.size() > 3) {
				recent.remove();
			}
		}
	}

	@Test
	void slotsBecomeNumberedPlacesForTranslators() {
		var line = new Line("x", "I miss {loss}, {ruler}. 100%", List.of("grief"));
		assertEquals("I miss %1$s, %2$s. 100%%", line.template());
		assertEquals(List.of("loss", "ruler"), line.slots());
		assertNotEquals(line.text(), line.said(new Facts().word("loss", "Bram").word("ruler", "Nic")));
	}

	/** An occasion that is also a condition would come true just by speaking. */
	@Test
	void occasionsAreNotAlsoConditions() {
		Set<String> occasions = new HashSet<>();
		PHRASES.lines().forEach(line -> occasions.add(line.when().getFirst()));
		for (Line line : PHRASES.lines()) {
			for (String condition : line.when().subList(1, line.when().size())) {
				assertFalse(occasions.contains(condition.replace("!", "")), line.id() + " uses the occasion " + condition);
			}
		}
	}
}
