package com.vailor.kingdom.domain.realm;

import static com.vailor.kingdom.TestData.temper;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.vailor.kingdom.TestData;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.person.Bonds;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.PersonName;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Rapport;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Friends, quarrels and how both come about. */
class BondsTest {
	private static final long DAY = 24000;
	private static final List<Deed> GRIEVANCES = List.of(Deed.LEFT_BEHIND, Deed.LAST_MEAL, Deed.TASTE, Deed.SLACKING);

	private static Realm realm() {
		return Realm.found(new UUID(5, 5), "Nic", "Ashford", "blue", "minecraft:overworld", new Spot(0, 64, 0), 0);
	}

	private static Subject person(int number, String... traits) {
		return new Subject(new UUID(0, number), new PersonName("P" + number, ""), Looks.PLAIN,
				new Personality(List.of(traits), "plain", "bread", "fish", 31L * number), 0);
	}

	private static Temper temperOf(Subject who) {
		return temper(who.personality().traits().toArray(String[]::new));
	}

	@Test
	void traitsAndTastesDecideHowFastFriendshipGrows() {
		assertTrue(mealsUntilFriends("kind") < mealsUntilFriends());
		assertTrue(mealsUntilFriends() < mealsUntilFriends("wary"));
		var one = new Personality(List.of("kind", "brave"), "plain", "bread", "fish", 3);
		var alike = new Personality(List.of("kind", "brave"), "warm", "bread", "meat", 4);
		var unlike = new Personality(List.of("timid"), "warm", "soup", "meat", 4);
		assertTrue(Rapport.pace(one, alike) > Rapport.pace(one, unlike));
		assertEquals(Rapport.pace(one, alike), Rapport.pace(alike, one));
	}

	private static int mealsUntilFriends(String... traits) {
		var bonds = new Bonds();
		var other = new UUID(0, 1);
		int meals = 1;
		while (!bonds.happened(other, Deed.SHARED_MEAL, 1, temper(traits))) {
			assertTrue(++meals < 100, "never friends");
		}
		return meals;
	}

	@Test
	void aFriendshipHasTheReasonThatDidMostForIt() {
		var bonds = new Bonds();
		var other = new UUID(0, 1);
		bonds.happened(other, Deed.SHARED_MEAL, 1, Temper.ORDINARY);
		assertEquals(Optional.empty(), bonds.why(other), "one meal is no reason");
		bonds.happened(other, Deed.RESCUED, 1, Temper.ORDINARY);
		bonds.happened(other, Deed.TASTE, 1, Temper.ORDINARY);
		assertEquals(Optional.of(Deed.RESCUED), bonds.why(other));
	}

	@Test
	void nobodyFallsOutWithoutAReason() {
		var quarrels = new Quarrels();
		Subject one = person(1, "grudge_keeper"), other = person(2);
		for (int i = 0; i < 500; i++) {
			assertTrue(quarrels.speakUp(one, other, temperOf(one), 20, i, 0).isEmpty());
		}
		quarrels.resent(one.id(), other.id(), Deed.SLACKING, "", 0);
		assertTrue(quarrels.speakUp(one, person(3), temperOf(one), 20, 0, 0).isEmpty(), "with the wrong person");
		assertTrue(quarrels.speakUp(one, other, temperOf(one), 20, 2 * DAY, 0).isEmpty(), "about something long past");
		quarrels.resent(one.id(), other.id(), Deed.SLACKING, "", 2 * DAY);
		assertEquals(Deed.SLACKING, quarrels.speakUp(one, other, temperOf(one), 20, 2 * DAY, 0).orElseThrow().over());
	}

	@Test
	void aQuarrelEndsByTimeOrByAFriendOrByTheRuler() {
		for (int way = 0; way < 3; way++) {
			var quarrels = new Quarrels();
			Subject one = person(1), other = person(2);
			quarrels.resent(one.id(), other.id(), Deed.LAST_MEAL, "", 0);
			Quarrel quarrel = quarrels.speakUp(one, other, Temper.ORDINARY, 2, 0, 0).orElseThrow();
			assertFalse(quarrel.isReady(100, 1), "over before it began");
			if (way == 1) {
				quarrels.talkedRound(other.id());
			} else if (way == 2) {
				assertFalse(quarrels.heardFrom(one.id()));
				assertFalse(quarrels.heardFrom(one.id()), "hearing one side twice is not hearing both");
				assertFalse(quarrels.of(one.id()).orElseThrow().isReady(100, 1));
				assertTrue(quarrels.heardFrom(other.id()));
			}
			assertTrue(quarrels.of(one.id()).orElseThrow().isReady(way == 0 ? DAY : 100, 1), "way " + way);
			quarrels.end(quarrel);
			assertTrue(quarrels.open().isEmpty());
			one.memories().add(Memory.Kind.MADE_UP, other.id(), "P2", 100, 1);
			quarrels.resent(one.id(), other.id(), Deed.LAST_MEAL, "", 200);
			assertTrue(quarrels.speakUp(one, other, Temper.ORDINARY, 2, 300, 0).isEmpty(), "at it again already");
		}
		var stubborn = new Quarrel(new UUID(0, 1), new UUID(0, 2), Deed.TASTE, "", 0, 0, false);
		assertTrue(stubborn.isReady(3 * DAY, 4), "even the worst grudge has an end");
	}

	/** The touchiest people there are, wronged all the time for two months, and then left in peace. */
	@Test
	void aTownNeverTearsItselfApart() {
		var random = new Random(9);
		Realm realm = realm();
		var people = new ArrayList<Subject>();
		for (int i = 0; i < 20; i++) {
			people.add(person(i + 1, i % 2 == 0 ? "grudge_keeper" : "wary"));
			realm.welcome(people.get(i));
		}
		Quarrels quarrels = realm.quarrels();
		int most = 0, all = 0;
		for (long now = 0; now < 60 * DAY; now += 600) {
			Subject one = people.get(random.nextInt(20)), other = people.get(random.nextInt(20));
			if (one == other) {
				continue;
			}
			quarrels.resent(one.id(), other.id(), GRIEVANCES.get(random.nextInt(4)), "", now);
			Quarrel begun = quarrels.speakUp(one, other, temperOf(one), 20, now, random.nextDouble()).orElse(null);
			if (begun != null) {
				all++;
				one.bonds().happened(other.id(), begun.over(), 1, temperOf(one));
				other.bonds().happened(one.id(), begun.over(), 0.5, temperOf(other));
			}
			long time = now;
			quarrels.open().stream().filter(quarrel -> quarrel.isReady(time, 4)).forEach(quarrels::end);
			most = Math.max(most, quarrels.open().size());
			for (Subject who : people) {
				who.bonds().forgive(600, temperOf(who));
				assertTrue(quarrels.open().stream().filter(quarrel -> quarrel.has(who.id())).count() <= 1, "two quarrels at once");
			}
		}
		assertTrue(all > 10, "only " + all + " quarrels, which proves nothing");
		assertTrue(most <= 3, most + " quarrels at once");
		for (Subject who : people) {
			who.bonds().all().values().forEach(bond -> assertTrue(bond.warmth() >= -0.5, "hatred: " + bond));
			who.bonds().forgive(40 * DAY, temperOf(who));
			who.bonds().all().values().forEach(bond -> assertFalse(bond.isDisliked(), "never forgiven: " + bond));
		}
	}

	/** The photographs need one on demand. */
	@Test
	void aQuarrelCanBeProvokedButOnlyOneEach() {
		var quarrels = new Quarrels();
		assertTrue(quarrels.provoke(person(1).id(), person(2).id(), Deed.TASTE, "cooked cod", 2).isPresent());
		assertTrue(quarrels.provoke(person(3).id(), person(2).id(), Deed.TASTE, "cooked cod", 2).isEmpty());
		assertEquals(1, quarrels.open().size());
	}

	@Test
	void quarrelsAndReasonsAreSaved() {
		Realm realm = realm();
		Subject one = person(1), other = person(2);
		realm.welcome(one);
		realm.welcome(other);
		one.bonds().happened(other.id(), Deed.RESCUED, 1, Temper.ORDINARY);
		realm.quarrels().resent(other.id(), one.id(), Deed.TASTE, "cooked cod", 5);
		realm.quarrels().speakUp(other, one, temper("grudge_keeper"), 2, 6, 0).orElseThrow();
		realm.quarrels().heardFrom(one.id());
		JsonElement saved = TestData.saved(realm);
		Realm loaded = TestData.loaded(saved);
		assertEquals(realm.quarrels().open(), loaded.quarrels().open());
		assertEquals(Optional.of(Deed.RESCUED), loaded.subject(one.id()).orElseThrow().bonds().why(other.id()));

		// A world from before there were quarrels, and a deed from a later version.
		saved.getAsJsonObject().remove("quarrels");
		saved.getAsJsonObject().getAsJsonArray("subjects").get(0).getAsJsonObject().getAsJsonObject("state").getAsJsonArray("bonds").get(0).getAsJsonObject()
				.getAsJsonObject("because").addProperty("sang_together", 3);
		Realm old = TestData.loaded(saved);
		assertTrue(old.quarrels().open().isEmpty());
		assertEquals(Optional.of(Deed.RESCUED), old.subject(one.id()).orElseThrow().bonds().why(other.id()));
	}

	@Test
	void theDeadHaveNoQuarrels() {
		Realm realm = realm();
		Subject one = person(1), other = person(2);
		realm.welcome(one);
		realm.welcome(other);
		realm.quarrels().resent(one.id(), other.id(), Deed.SLACKING, "", 0);
		realm.quarrels().speakUp(one, other, Temper.ORDINARY, 2, 0, 0).orElseThrow();
		realm.bury(other.id(), 1, "");
		assertTrue(realm.quarrels().open().isEmpty());
	}
}
