package com.vailor.kingdom.domain.person;

import static com.vailor.kingdom.TestData.temper;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.domain.mind.Activity;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PersonTest {
	private static final int DAY = 24000;
	private static final UUID FRIEND = new UUID(1, 1);
	private static final UUID OTHER = new UUID(1, 2);

	private static Subject someone(String... traits) {
		return new Subject(new UUID(0, 0), new PersonName("Edda", "Fenn"), Looks.PLAIN, new Personality(List.of(traits), "plain", "bread", "fish", 1), 0);
	}

	// ---- Needs

	@Test
	void needsRunDownAndRecover() {
		Needs after = Needs.CONTENT.after(DAY / 2, Activity.WANDER, Temper.ORDINARY, 0, false);
		assertTrue(after.food() < 0.5 && after.rest() < 0.6 && after.company() < 0.7);
		Needs slept = after.after(8000, Activity.SLEEP, Temper.ORDINARY, 0.6, false);
		assertTrue(slept.rest() > 0.95 && slept.food() < after.food());
	}

	@Test
	void aBadBedRestsLess() {
		Needs tired = new Needs(1, 0, 1, 1, 1);
		double ground = tired.after(5000, Activity.SLEEP, Temper.ORDINARY, 0, false).rest();
		double bed = tired.after(5000, Activity.SLEEP, Temper.ORDINARY, 1, false).rest();
		assertTrue(bed > ground * 1.4);
	}

	@Test
	void needsStayInRangeWhateverHappens() {
		Needs worst = Needs.CONTENT.after(1e9, Activity.WANDER, Temper.ORDINARY, 0, true);
		assertEquals(new Needs(0, 0, 0, 0, 0), worst);
		assertEquals(1, new Needs(Double.NaN, 0, 0, 0, 0).food());
	}

	@Test
	void timeNobodySawLeavesPeopleAsAnOrdinaryDayWould() {
		Needs later = new Needs(0, 0.1, 0, 0, 0).unwatched(10 * DAY);
		assertEquals(new Needs(0.75, 0.75, 0.75, 0.75, 0.75), later);
	}

	// ---- Memories

	@Test
	void memoriesFadeAndSomeStay() {
		var memories = new Memories();
		memories.add(Memory.Kind.FED, FRIEND, "bread", 0, 1);
		memories.add(Memory.Kind.LOSS, OTHER, "Bram", 0, 1);
		memories.fade(5 * DAY, Temper.ORDINARY);
		assertTrue(memories.strongest(Memory.Kind.FED).orElseThrow().strength() < 0.2);
		memories.fade(200 * DAY, Temper.ORDINARY);
		assertTrue(memories.strongest(Memory.Kind.FED).isEmpty(), "small things are forgotten");
		assertEquals(0.3, memories.strongest(Memory.Kind.LOSS).orElseThrow().strength(), 1e-9, "a death is not");
		assertEquals(0, memories.grief(), 1e-9, "but it stops hurting");
	}

	@Test
	void grudgesLastAndTheForgivingLetGo() {
		assertTrue(hurtAfter("grudge_keeper") > hurtAfter() * 1.5);
		assertTrue(hurtAfter("forgiving") < hurtAfter() * 0.7);
	}

	private static double hurtAfter(String... traits) {
		var memories = new Memories();
		memories.add(Memory.Kind.HURT_BY, FRIEND, "Nic", 0, 1);
		memories.fade(4 * DAY, temper(traits));
		return memories.strongest(Memory.Kind.HURT_BY).map(Memory::strength).orElse(0.0);
	}

	@Test
	void theSameThingAgainFreshensTheMemory() {
		var memories = new Memories();
		memories.add(Memory.Kind.FED, FRIEND, "bread", 0, 1);
		memories.fade(2 * DAY, Temper.ORDINARY);
		memories.add(Memory.Kind.FED, FRIEND, "stew", 2 * DAY, 1);
		assertEquals(1, memories.all().size());
		assertEquals("stew", memories.all().getFirst().detail());
		assertTrue(memories.all().getFirst().strength() > Memory.Kind.FED.impact());
	}

	@Test
	void theWeakestGiveWayWhenThereAreTooMany() {
		var memories = new Memories();
		memories.add(Memory.Kind.SAVED, FRIEND, "Nic", 0, 1);
		for (int i = 0; i < 100; i++) {
			memories.add(Memory.Kind.GOOD_TALK, new UUID(2, i), "", i, 1);
		}
		assertEquals(Memories.MOST, memories.all().size());
		assertEquals(Memory.Kind.SAVED, memories.all().getFirst().kind());
	}

	// ---- Bonds and skill

	@Test
	void bondsGrowSlowerTheStrongerTheyAre() {
		var bonds = new Bonds();
		for (int i = 0; i < 200; i++) {
			bonds.met(FRIEND, 0.1, Temper.ORDINARY);
			bonds.met(OTHER, -0.1, Temper.ORDINARY);
		}
		assertTrue(bonds.with(FRIEND).isFriend() && bonds.with(FRIEND).warmth() <= 1);
		assertTrue(bonds.with(OTHER).isDisliked() && bonds.with(OTHER).warmth() >= -1);
		assertEquals(Bond.STRANGER, bonds.with(new UUID(9, 9)));
	}

	@Test
	void warmPeopleBondFasterThanWaryOnes() {
		assertTrue(warmthAfter("kind") > warmthAfter() && warmthAfter() > warmthAfter("wary"));
	}

	private static double warmthAfter(String... traits) {
		var bonds = new Bonds();
		for (int i = 0; i < 3; i++) {
			bonds.met(FRIEND, 0.1, temper(traits));
		}
		return bonds.with(FRIEND).warmth();
	}

	@Test
	void practiceMakesPerfectSlowly() {
		assertEquals(0.5, skillAfter(8 * 11000), 1e-6);
		assertTrue(skillAfter(80 * 11000) < 1);
		assertTrue(skillAfter(11000, "quick_learner") > skillAfter(11000) * 1.8);
	}

	private static double skillAfter(int ticks, String... traits) {
		var skills = new Skills();
		skills.practise("farmer", ticks, temper(traits));
		return skills.at("farmer");
	}

	@Test
	void rankIsEarnedByDeedsAndNeverByTimeAlone() {
		assertEquals(Rank.RECRUIT, Rank.of(new Service(500, 0, 0, 0, 0)));
		assertEquals(Rank.RECRUIT, Rank.of(new Service(0, 500, 50, 0, 0)), "nor by one wild night");
		assertEquals(Rank.RECRUIT, Rank.of(new Service(2, 1, 0, 0, 0)));
		assertEquals(Rank.GUARD, Rank.of(new Service(2, 2, 0, 0, 0)));
		assertEquals(Rank.GUARD, Rank.of(new Service(2, 0, 1, 0, 0)), "a life is worth more than a monster");
		assertEquals(Rank.SERGEANT, Rank.of(new Service(5, 10, 0, 0, 0)));
		assertEquals(Rank.CAPTAIN, Rank.of(new Service(12, 0, 10, 0, 0)));
	}

	@Test
	void aWatchCountsOnceAndOnlyWhenKept() {
		Service service = Service.NONE;
		for (int t = 0; t < Service.A_WATCH - 20; t += 20) {
			service = service.onWatch(20, 12000 + t);
		}
		assertEquals(0, service.watches());
		service = service.onWatch(20, 12000).onWatch(20, 12000);
		assertEquals(1, service.watches());
		for (int t = 0; t < 12000; t += 20) {
			service = service.onWatch(20, 12000);
		}
		assertEquals(1, service.watches(), "one night is one watch");
		assertEquals(1, service.onWatch(20, 24000).watches(), "another begins at dawn");
		assertEquals(20, service.onWatch(20, 24000).watched());
	}

	@Test
	void promotionIsNoticedOnce() {
		Subject guard = someone();
		assertFalse(guard.served(new Service(2, 1, 0, 0, 0)));
		assertTrue(guard.served(new Service(2, 2, 0, 0, 0)));
		assertFalse(guard.served(new Service(3, 2, 0, 0, 0)));
	}

	@Test
	void paceIsPersonal() {
		assertTrue(temper("brisk").pace() > 1.1 && temper("unhurried").pace() < 0.9);
	}

	// ---- Downed and rescued

	@Test
	void aDownedPersonCanBeRescuedInTime() {
		Subject edda = someone();
		edda.follow();
		edda.goDown();
		assertEquals(Orders.NONE, edda.orders());
		edda.lieHurt(Injury.TIME_TO_LIVE - 20, false);
		assertFalse(edda.injury().isFatal());
		assertFalse(edda.tend(Injury.CARE_NEEDED - 1));
		assertTrue(edda.tend(1));
		assertNull(edda.injury());
	}

	@Test
	void timeStandsStillWhileTheyAreHelpedOrTheRulerIsAway() {
		Subject edda = someone();
		edda.goDown();
		edda.lieHurt(10 * Injury.TIME_TO_LIVE, true);
		assertNotNull(edda.injury());
		assertFalse(edda.injury().isFatal());
		edda.lieHurt(Injury.TIME_TO_LIVE, false);
		assertTrue(edda.injury().isFatal());
	}

	// ---- Looks

	@Test
	void looksSurviveBeingSent() {
		var random = new Random(3);
		for (int i = 0; i < 200; i++) {
			Looks looks = Looks.random(random, i % 2 == 0 ? Looks.Style.FEMININE : Looks.Style.MASCULINE);
			assertEquals(looks, Looks.decode(looks.encode()));
		}
		assertEquals(Looks.PLAIN, Looks.decode("nonsense"));
	}

	@Test
	void thousandsOfDifferentLooks() {
		var random = new Random(5);
		var seen = new HashSet<Looks>();
		for (int i = 0; i < 5000; i++) {
			seen.add(Looks.random(random, i % 2 == 0 ? Looks.Style.FEMININE : Looks.Style.MASCULINE));
		}
		assertTrue(seen.size() > 4900, "only " + seen.size());
	}

	@Test
	void theLeastServiceForARankEarnsJustThat() {
		for (Rank rank : Rank.values()) {
			assertEquals(rank, Rank.of(rank.earnedBy()));
		}
	}
}
