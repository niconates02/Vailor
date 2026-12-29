package com.vailor.kingdom.domain.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.TestData;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.Survey;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.PersonName;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.domain.realm.Contentment.Level;
import com.vailor.kingdom.domain.realm.Contentment.Reason;
import com.vailor.kingdom.domain.work.Mastery;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** How people find life in the realm, and what comes of it. */
class ContentmentTest {
	private static final Map<String, BuildingKind> KINDS = TestData.DATA.kinds();
	private static final long DAY = 24000;

	private final Realm realm = Realm.found(new UUID(5, 5), "Nic", "Ashford", "blue", "minecraft:overworld", new Spot(0, 64, 0), 0);

	private Subject person(int number, String... traits) {
		var who = new Subject(new UUID(0, number), new PersonName("P" + number, ""), Looks.PLAIN, new Personality(List.of(traits), "plain", "bread", "fish", number), 0);
		who.setNeeds(new Needs(0.7, 0.7, 0.7, 1, 0.7));
		realm.welcome(who);
		return who;
	}

	private Building building(String kind, int at, double comfort) {
		var made = new Building(new UUID(7, at), kind, new Spot(at, 65, 0), new Survey(true, List.of(), null, List.of(new Spot(at, 64, 1)), List.of(), List.of(), List.of(), 12, comfort), 0);
		realm.add(made);
		return made;
	}

	private Contentment how(Subject who) {
		return Contentment.of(realm, KINDS, who);
	}

	private static List<Reason> told(Contentment how) {
		return how.told().stream().map(Contentment.Cause::reason).toList();
	}

	@Test
	void anOrdinaryLifeIsAContentOne() {
		Subject who = person(1);
		realm.giveBed(who, new Subject.Bed(building("home", 10, 0.5).id(), new Spot(10, 64, 1)));
		realm.givePost(who, new Subject.Job(building("farm", 20, 0).id(), "farmer", false), 1);
		assertEquals(Level.CONTENT, how(who).level());
		assertEquals(0, how(who).spirits(), 1e-9);
	}

	@Test
	void theReasonsGivenAreTrueAndExplainTheWord() {
		Subject who = person(1, "hard_working"), friend = person(2);
		realm.giveBed(who, new Subject.Bed(building("home", 10, 0.9).id(), new Spot(10, 64, 1)));
		realm.givePost(who, new Subject.Job(building("farm", 20, 0).id(), "farmer", false), 1);
		for (int i = 0; i < 30; i++) {
			who.bonds().happened(friend.id(), Deed.SHARED_MEAL, 1, Temper.ORDINARY);
		}
		Contentment happy = how(who);
		assertEquals(Level.HAPPY, happy.level());
		assertTrue(happy.told().size() >= 2 && happy.told().size() <= 3, happy.told().toString());
		assertEquals(new Contentment.Cause(Reason.CLOSE_FRIEND, "P2", 0.13), happy.told().getFirst());
		who.setNeeds(new Needs(0.05, 0.1, 0.1, 1, 0.7));
		who.memories().add(Memory.Kind.LOSS, new UUID(9, 9), "Bram", 0, 1);
		Contentment sad = how(who);
		assertEquals(Level.MISERABLE, sad.level());
		assertEquals(List.of(Reason.STARVING, Reason.GRIEF, Reason.CLOSE_FRIEND), told(sad));
		assertEquals("Bram", sad.told().get(1).word());
		assertEquals(List.of(Reason.STARVING, Reason.GRIEF), sad.weighing().stream().map(Contentment.Cause::reason).toList(), "a friend weighs on nobody");
		assertEquals(List.of(Reason.CLOSE_FRIEND), sad.helping().stream().map(Contentment.Cause::reason).toList());
	}

	@Test
	void whatTheRulerDoesCounts() {
		Subject who = person(1);
		double before = how(who).score();
		who.memories().add(Memory.Kind.HURT_BY, realm.ruler(), "Nic", 0, 1);
		assertTrue(how(who).score() < before - 0.1);
		who.memories().add(Memory.Kind.GRANTED, realm.ruler(), "that window", 0, 1);
		assertEquals(before, how(who).score(), 0.05, "a kindness makes up for a blow");
	}

	@Test
	void spiritsShowInTheWork() {
		assertTrue(Mastery.ticks(100, 0.5, 1) < Mastery.ticks(100, 0.5) && Mastery.ticks(100, 0.5) < Mastery.ticks(100, 0.5, -1));
		assertTrue(Mastery.ticks(100, 0, -1) <= 115, "the miserable still get things done");
	}

	@Test
	void wordOfAnUnhappyTownGetsAround() {
		var bad = new Arrivals.Town(6, 1, 99, true, Level.MISERABLE);
		assertEquals(List.of(Arrivals.Hindrance.UNHAPPY), Arrivals.hindrances(realm, bad, 0));
		assertEquals(List.of(), Arrivals.hindrances(realm, new Arrivals.Town(2, 1, 99, true, Level.MISERABLE), 0), "two people are not a bad name");
		assertTrue(arrival(Level.UNEASY) >= arrival(Level.CONTENT) + DAY - 100, "nobody thinks twice");
		assertEquals(arrival(Level.HAPPY), arrival(Level.CONTENT));
	}

	private long arrival(Level feeling) {
		realm.expectNewcomer(null);
		for (long now = 0; now < 9 * DAY; now += 100) {
			if (Arrivals.isTime(realm, new Arrivals.Town(6, 1, 99, true, feeling), now, now, 0.5)) {
				return now;
			}
		}
		throw new AssertionError("nobody came");
	}

	@Test
	void theTownIsWhatItsPeopleAre() {
		var all = new ArrayList<Contentment>();
		for (int i = 1; i <= 6; i++) {
			all.add(how(person(i)));
		}
		Contentment town = Contentment.ofAll(all);
		assertEquals(all.getFirst().score(), town.score(), 1e-9);
		assertEquals(List.of(Reason.NO_BED, Reason.NO_WORK), told(town), "all of them sleep on the ground");
		assertFalse(Contentment.ofAll(List.of()).level() == Level.UNEASY, "an empty town is nobody's fault");
	}
}
