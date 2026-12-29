package com.vailor.kingdom.domain.realm;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.mind.Hours;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.TestData;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.Shortfall;
import com.vailor.kingdom.domain.building.Survey;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.PersonName;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.domain.realm.Arrivals.Hindrance;
import com.vailor.kingdom.domain.realm.Arrivals.Town;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RealmTest {
	private static final String OVERWORLD = "minecraft:overworld";
	private static final Map<String, BuildingKind> KINDS = TestData.DATA.kinds();
	private static final long DAY = 24000;
	private int people;

	private static Realm realm() {
		return Realm.found(new UUID(5, 5), "Nic", "Ashford", "blue", OVERWORLD, new Spot(0, 64, 0), 0);
	}

	private Subject person(String... traits) {
		return new Subject(new UUID(0, ++people), new PersonName("P" + people, ""), Looks.PLAIN,
				new Personality(List.of(traits), "plain", "bread", "fish", people), 0);
	}

	private static Building building(String kind, int at, int beds) {
		List<Spot> spots = IntStream.range(0, beds).mapToObj(i -> new Spot(at + i, 64, 1)).toList();
		return new Building(new UUID(7, at), kind, new Spot(at, 65, 0),
				new Survey(true, List.of(), null, spots, List.of(), List.of(), List.of(), 12, 0.5), 0);
	}

	private static void ruin(Building building, boolean bedsToo) {
		Survey was = building.survey();
		building.surveyed(new Survey(true, List.of(new Shortfall("light", 4, 9, List.of())), new Box(
				building.charter(), building.charter()), bedsToo ? List.of() : was.beds(), List.of(), List.of(), List.of(), 12, 0.5), spot -> null);
	}

	// ---- Beds and posts

	@Test
	void noTwoPeopleEverShareABedOrAPost() {
		var realm = realm();
		realm.add(building("home", 10, 3));
		realm.add(building("home", 20, 2));
		realm.add(building("farm", 30, 0));
		realm.add(building("guard_post", 40, 0));
		var random = new Random(1);
		for (int round = 0; round < 300; round++) {
			if (random.nextInt(3) == 0 && realm.population() < 12) {
				realm.welcome(person());
			}
			if (random.nextInt(6) == 0 && realm.population() > 0) {
				Subject who = realm.subjects().iterator().next();
				Passing.mourn(realm, who.id(), round, "");
			}
			if (random.nextInt(8) == 0) {
				realm.buildings().stream().skip(random.nextInt(4)).findFirst().ifPresent(building -> realm.remove(building.id()));
			}
			if (random.nextInt(4) == 0) {
				realm.add(building(List.of("home", "farm", "guard_post").get(random.nextInt(3)), 100 + round * 10, 2));
			}
			Stewardship.settle(realm, KINDS, round);
			var beds = new HashSet<Subject.Bed>();
			for (Subject subject : realm.subjects()) {
				assertTrue(subject.bed() == null || beds.add(subject.bed()), "two in one bed");
				if (subject.job() != null) {
					int places = Stewardship.postOf(realm, KINDS, subject).orElseThrow().places();
					assertTrue(realm.holders(subject.job().building(), subject.job().post()) <= places, "too many at one post");
				}
			}
		}
	}

	@Test
	void aTakenBedCannotBeGivenAgain() {
		var realm = realm();
		realm.add(building("home", 10, 1));
		Subject first = person(), second = person();
		realm.welcome(first);
		realm.welcome(second);
		Stewardship.settle(realm, KINDS, 0);
		assertNotNull(first.bed());
		assertNull(second.bed());
		assertFalse(realm.giveBed(second, first.bed()));
		assertNull(second.bed());
	}

	@Test
	void theFarmIsStaffedBeforeTheWatchAndTheRightPeopleAreChosen() {
		var realm = realm();
		realm.add(building("guard_post", 40, 0));
		realm.add(building("farm", 30, 0));
		Subject brave = person("brave"), early = person("early_riser"), timid = person("timid");
		List.of(timid, brave, early).forEach(realm::welcome);
		Stewardship.settle(realm, KINDS, 0);
		assertEquals("farmer", early.job().post());
		assertEquals(List.of("farmer", "farmer", "guard"), realm.subjects().stream().map(s -> s.job().post()).sorted().toList());
	}

	@Test
	void theRulersChoiceStandsAndTheExcusedAreLeftAlone() {
		var realm = realm();
		Building farm = building("farm", 30, 0), watch = building("guard_post", 40, 0);
		realm.add(farm);
		Subject timid = person("timid"), idle = person("idle");
		realm.welcome(timid);
		realm.welcome(idle);
		realm.add(watch);
		assertTrue(realm.givePost(timid, new Subject.Job(watch.id(), "guard", true), 2));
		idle.excuse();
		Stewardship.settle(realm, KINDS, 0);
		assertEquals("guard", timid.job().post());
		assertNull(idle.job());
	}

	@Test
	void aHomeLackingLightKeepsItsPeopleButOneWithoutBedsDoesNot() {
		var realm = realm();
		Building home = building("home", 10, 1);
		realm.add(home);
		Subject edda = person();
		realm.welcome(edda);
		Stewardship.settle(realm, KINDS, 0);
		ruin(home, false);
		Stewardship.settle(realm, KINDS, 0);
		assertNotNull(edda.bed());
		ruin(home, true);
		var changes = Stewardship.settle(realm, KINDS, 0);
		assertNull(edda.bed());
		assertTrue(changes.getFirst() instanceof Stewardship.LostBed);
		assertTrue(edda.memories().strongest(Memory.Kind.LOST_BED).isPresent());
	}

	@Test
	void aLostWorkplaceFreesItsPeople() {
		var realm = realm();
		Building farm = building("farm", 30, 0);
		realm.add(farm);
		Subject edda = person();
		realm.welcome(edda);
		Stewardship.settle(realm, KINDS, 0);
		realm.remove(farm.id());
		Stewardship.settle(realm, KINDS, 0);
		assertNull(edda.job());
	}

	// ---- Land and the hearthstone

	@Test
	void realmsKeepTheirDistance() {
		var realm = realm();
		assertTrue(realm.isTooCloseTo(OVERWORLD, new Spot(143, 64, 0)));
		assertFalse(realm.isTooCloseTo(OVERWORLD, new Spot(144, 64, 0)));
		assertFalse(realm.isTooCloseTo("minecraft:the_nether", new Spot(0, 64, 0)));
		assertTrue(realm.contains(OVERWORLD, new Spot(64, 200, -64)));
		assertFalse(realm.contains(OVERWORLD, new Spot(65, 64, 0)));
	}

	@Test
	void aLostHearthstoneCanBeReplacedNearbyAndNothingIsLost() {
		var realm = realm();
		realm.add(building("home", 10, 1));
		realm.welcome(person());
		assertFalse(realm.relight(OVERWORLD, new Spot(1, 64, 1)), "it still has one");
		realm.hearthLost();
		assertFalse(realm.relight(OVERWORLD, new Spot(500, 64, 0)), "too far off");
		assertTrue(realm.relight(OVERWORLD, new Spot(5, 64, 5)));
		assertEquals(1, realm.population());
		assertEquals(1, realm.buildings().size());
		assertEquals(new Spot(5, 64, 5), realm.hearth());
	}

	@Test
	void anEmptyRealmCanMoveAnywhere() {
		var realm = realm();
		realm.hearthLost();
		assertTrue(realm.relight("minecraft:the_nether", new Spot(900, 64, 0)));
	}

	// ---- Newcomers

	@Test
	void whatKeepsPeopleAway() {
		var realm = realm();
		assertEquals(List.of(), Arrivals.hindrances(realm, new Town(0, 1, 0, false), 0), "the first brings their own food");
		assertEquals(List.of(Hindrance.NO_BED), Arrivals.hindrances(realm, new Town(1, 0, 9, false), 0));
		assertEquals(List.of(Hindrance.NO_FOOD), Arrivals.hindrances(realm, new Town(3, 1, 11, false), 0));
		assertEquals(List.of(), Arrivals.hindrances(realm, new Town(3, 1, 12, false), 0));
		assertEquals(List.of(Hindrance.FULL), Arrivals.hindrances(realm, new Town(20, 5, 999, true), 0));
		realm.troubled(1000);
		assertEquals(List.of(Hindrance.NOT_SAFE), Arrivals.hindrances(realm, new Town(1, 1, 9, false), 1000 + DAY));
		assertEquals(List.of(), Arrivals.hindrances(realm, new Town(1, 1, 9, true), 1000 + DAY), "a guard reassures people");
		assertEquals(List.of(), Arrivals.hindrances(realm, new Town(1, 1, 9, false), 1000 + 2 * DAY));
		realm.hearthLost();
		assertEquals(List.of(Hindrance.NO_HEARTH), Arrivals.hindrances(realm, new Town(1, 1, 9, false), 9 * DAY));
	}

	@Test
	void theFirstPersonComesTheNextMorning() {
		for (double luck : new double[] {0, 0.5, 0.99}) {
			var realm = realm();
			long ready = 9000;
			Long came = arrival(realm, ready, luck);
			assertTrue(came > DAY && came < DAY + 6000, "came at " + came);
		}
	}

	private static Long arrival(Realm realm, long from, double luck) {
		for (long now = from; now < from + 5 * DAY; now += 100) {
			if (Arrivals.isTime(realm, new Town(0, 1, 0, false), now, now, luck)) {
				return now;
			}
		}
		throw new AssertionError("Nobody came");
	}

	@Test
	void peopleComeAtMostOnceADayAndOnlyInTheMorning() {
		var realm = realm();
		var random = new Random(3);
		var came = new ArrayList<Long>();
		for (long now = 0; now < 40 * DAY; now += 100) {
			if (Arrivals.isTime(realm, new Town(0, 1, 0, false), now, now, random.nextDouble())) {
				came.add(now);
			}
		}
		assertTrue(came.size() >= 20 && came.size() <= 40, came.size() + " came");
		for (int i = 0; i < came.size(); i++) {
			assertTrue(came.get(i) % DAY < 9600, "came at " + came.get(i) % DAY);
			assertTrue(i == 0 || came.get(i) - came.get(i - 1) >= 5000);
		}
	}

	@Test
	void losingTheBedPutsThemOff() {
		var realm = realm();
		Arrivals.isTime(realm, new Town(0, 1, 0, false), 0, 0, 0);
		assertNotNull(realm.newcomerAt());
		Arrivals.isTime(realm, new Town(0, 0, 0, false), 100, 100, 0);
		assertNull(realm.newcomerAt());
	}

	// ---- New people

	@Test
	void newPeopleAreAllDifferent() {
		var settlers = TestData.DATA.settlers().orElseThrow();
		var present = new ArrayList<Subject>();
		var random = new Random(8);
		var names = new HashSet<String>();
		var characters = new HashSet<Personality>();
		for (int i = 0; i < 20; i++) {
			Subject next = settlers.create(random, present, 0);
			for (Subject other : present) {
				assertTrue(next.looks().differences(other.looks()) >= 3, next.looks() + " looks like " + other.looks());
			}
			assertTrue(names.add(next.name().given()), "two people called " + next.name());
			assertTrue(characters.add(next.personality()));
			int traits = next.personality().traits().size();
			assertTrue(traits == 2 || traits == 3);
			for (String a : next.personality().traits()) {
				for (String b : next.personality().traits()) {
					assertTrue(a.equals(b) || !TestData.trait(a).clashesWith(TestData.trait(b)), a + " with " + b);
				}
			}
			assertFalse(next.personality().likes().equals(next.personality().dislikes()));
			present.add(next);
		}
	}

	// ---- Defence

	@Test
	void aBarracksHasSomeoneAwakeByDayAndByNight() {
		var realm = realm();
		realm.add(building("barracks", 0, 4));
		for (int i = 0; i < 2; i++) {
			realm.welcome(person());
			Stewardship.settle(realm, KINDS, 0);
		}
		assertEquals(Set.of("guard", "day_guard"), realm.subjects().stream().map(s -> s.job().post()).collect(Collectors.toSet()), "the first two share day and night");
		List<Post> posts = KINDS.get("barracks").posts();
		for (double hour = 0; hour < 24; hour += 0.25) {
			double now = hour;
			assertTrue(posts.stream().anyMatch(post -> Hours.isBetween(now, post.from(), post.until())), "nobody is on watch at " + hour);
		}
	}

	@Test
	void routesKeepTheOrderInWhichTheirPostsWerePutUp() {
		var defence = new Defence();
		Spot a = new Spot(1, 0, 0), b = new Spot(2, 0, 0), c = new Spot(3, 0, 0);
		defence.put(a, 1);
		defence.put(b, 1);
		defence.put(c, 2);
		assertEquals(List.of(a, b), defence.route(1));
		assertEquals(2, defence.latestRoute());
		defence.put(a, 2);
		assertEquals(List.of(c, a), defence.route(2), "one post is in one route");
		assertEquals(List.of(b), defence.route(1));
		assertTrue(defence.remove(b));
		assertEquals(0, defence.routeAt(b));
		assertEquals(List.of(), defence.route(0), "no route is no route");
	}

	@Test
	void anAlarmRemembersHowItWent() {
		var defence = new Defence();
		defence.note(Alarm::oneBeaten);
		assertNull(defence.alarm(), "nothing is noted while all is quiet");
		defence.raise(Alarm.rung(100, "Edda", new Spot(0, 0, 0), null, ""));
		assertTrue(defence.isAlarmed());
		defence.note(alarm -> alarm.sighted(140, new Spot(9, 0, 0), "zombie"));
		defence.note(alarm -> alarm.sighted(150, new Spot(8, 0, 0), "spider"));
		defence.note(Alarm::oneBeaten);
		assertTrue(defence.alarm().wasHarmless());
		defence.note(Alarm::oneDown);
		defence.note(alarm -> alarm.ended(300, "Bram"));
		assertFalse(defence.isAlarmed());
		defence.note(Alarm::oneDied);
		assertEquals(new Alarm(100, "Edda", new Spot(0, 0, 0), new Spot(8, 0, 0), "zombie", 150, 1, 1, 0, 300, "Bram"), defence.alarm(), "what came later is another story");
	}

	// ---- Death

	@Test
	void onlyThoseWhoKnewThemGrieve() {
		var realm = realm();
		Subject lost = person(), friend = person(), stranger = person(), enemy = person();
		List.of(lost, friend, stranger, enemy).forEach(realm::welcome);
		for (int i = 0; i < 20; i++) {
			friend.bonds().met(lost.id(), 0.1, Temper.ORDINARY);
			enemy.bonds().met(lost.id(), -0.1, Temper.ORDINARY);
		}
		assertEquals(List.of(friend), Passing.mourn(realm, lost.id(), 100, "zombie"));
		assertTrue(friend.memories().grief() > 0.5);
		assertEquals(0, stranger.memories().grief());
		assertEquals(3, realm.population());
		assertEquals("P1", realm.departed().getFirst().name());
		assertEquals(100, realm.lastTrouble());
		assertEquals(List.of(), Passing.mourn(realm, lost.id(), 100, "zombie"), "nobody dies twice");
	}
}
