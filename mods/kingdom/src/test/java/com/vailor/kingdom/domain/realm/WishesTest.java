package com.vailor.kingdom.domain.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.vailor.kingdom.TestData;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.Survey;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.PersonName;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.domain.speech.Facts;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** What people ask of their ruler. */
class WishesTest {
	private static final Map<String, BuildingKind> KINDS = TestData.DATA.kinds();
	private static final long DAY = 24000;

	/** A world that has nothing in it until it is put there. */
	private static final class Around implements Wishes.Site {
		private int windows;
		private String flower = "";
		private String colour = "none";
		private String tool = "";

		@Override
		public int windows(Building home) {
			return windows;
		}

		@Override
		public boolean hasFlower(Building home, String wanted) {
			return flower.equals(wanted);
		}

		@Override
		public String bedColour(Spot bed) {
			return colour;
		}

		@Override
		public String toolName(Subject who) {
			return tool;
		}
	}

	private static Realm realm() {
		return Realm.found(new UUID(5, 5), "Nic", "Ashford", "blue", "minecraft:overworld", new Spot(0, 64, 0), 0);
	}

	private static Subject person(int number, String... traits) {
		return new Subject(new UUID(0, number), new PersonName("P" + number, ""), Looks.PLAIN,
				new Personality(List.of(traits), "plain", "bread", "fish", 31L * number), 0);
	}

	private static Building building(String kind, int at, int beds, double comfort) {
		List<Spot> spots = IntStream.range(0, beds).mapToObj(i -> new Spot(at + i, 64, 1)).toList();
		var box = new Box(new Spot(at, 64, 0), new Spot(at + 5, 66, 5));
		return new Building(new UUID(7, at), kind, new Spot(at, 65, 0),
				new Survey(true, List.of(), box, spots, List.of(), List.of(), List.of(new Spot(at, 64, 3)), 12, comfort), 0);
	}

	private static Set<Wish.Kind> kinds(List<Wish> wishes) {
		return wishes.stream().map(Wish::kind).collect(Collectors.toCollection(() -> EnumSet.noneOf(Wish.Kind.class)));
	}

	@Test
	void peopleAskOnlyForWhatTheyLackAndCouldHave() {
		Realm realm = realm();
		Subject one = person(1);
		realm.welcome(one);
		var around = new Around();
		assertEquals(List.of(), Wishes.possible(realm, KINDS, one, around, 0), "someone with no home and no work has more pressing cares");
		Building home = building("home", 10, 1, 0.9);
		realm.add(home);
		realm.giveBed(one, new Subject.Bed(home.id(), home.survey().beds().getFirst()));
		assertEquals(EnumSet.of(Wish.Kind.WINDOW, Wish.Kind.FLOWER, Wish.Kind.BED), kinds(Wishes.possible(realm, KINDS, one, around, 0)));
		around.windows = 9;
		Wish flower = Wishes.possible(realm, KINDS, one, around, 0).stream().filter(wish -> wish.kind() == Wish.Kind.FLOWER).findFirst().orElseThrow();
		around.flower = flower.what();
		assertEquals(EnumSet.of(Wish.Kind.BED), kinds(Wishes.possible(realm, KINDS, one, around, 0)));
	}

	@Test
	void aWishComesTrueInTheWorldAndNotBefore() {
		Realm realm = realm();
		Subject one = person(1), friend = person(2);
		realm.welcome(one);
		realm.welcome(friend);
		Building home = building("home", 10, 1, 0.4), other = building("home", 30, 1, 0.4), farm = building("farm", 50, 0, 0);
		List.of(home, other, farm).forEach(realm::add);
		realm.giveBed(one, new Subject.Bed(home.id(), home.survey().beds().getFirst()));
		realm.giveBed(friend, new Subject.Bed(other.id(), other.survey().beds().getFirst()));
		realm.givePost(one, new Subject.Job(farm.id(), "farmer", false), 1);
		for (int i = 0; i < 20; i++) {
			one.bonds().happened(friend.id(), Deed.SHARED_MEAL, 1, Temper.ORDINARY);
			friend.bonds().happened(one.id(), Deed.SHARED_MEAL, 1, Temper.ORDINARY);
		}
		var around = new Around();
		List<Wish> wishes = Wishes.possible(realm, KINDS, one, around, 0);
		assertEquals(EnumSet.complementOf(EnumSet.of(Wish.Kind.POST)), kinds(wishes));
		for (Wish wish : wishes) {
			assertFalse(Wishes.isGranted(realm, KINDS, one, wish, around), wish + " before anything was done");
			assertFalse(Wishes.isMoot(realm, KINDS, one, wish, DAY), wish.toString());
			assertTrue(Wishes.isMoot(realm, KINDS, one, wish, 9 * DAY), "they never let it go");
			around.windows = 1;
			around.flower = wish.what();
			around.colour = wish.what();
			around.tool = "Old Biter";
			home.surveyed(building("home", 10, 1, 0.6).survey(), spot -> null);
			if (wish.kind() == Wish.Kind.MOVE_IN) {
				assertEquals(friend.id(), wish.about());
				other.surveyed(building("home", 30, 2, 0.4).survey(), spot -> null);
				realm.giveBed(one, Wishes.freeBedNear(realm, KINDS, friend).orElseThrow());
			}
			assertTrue(Wishes.isGranted(realm, KINDS, one, wish, around), wish + " though it was done");
			realm.giveBed(one, new Subject.Bed(home.id(), home.survey().beds().getFirst()));
			home.surveyed(building("home", 10, 1, 0.4).survey(), spot -> null);
			around.windows = 0;
			around.flower = "";
			around.colour = "none";
			around.tool = "";
		}
	}

	@Test
	void thereAreFewWishesAtATimeAndNobodyIsNeverContent() {
		Realm realm = realm();
		for (int i = 1; i <= 20; i++) {
			realm.welcome(person(i));
		}
		int asked = 0;
		for (Subject who : realm.subjects()) {
			assertFalse(Wishes.mayAsk(realm, who, 100), "asks before they have unpacked");
			if (Wishes.mayAsk(realm, who, DAY)) {
				who.ask(new Wish(Wish.Kind.BED, "red", null, 0, DAY));
				asked++;
			}
		}
		assertEquals(3, asked);
		Subject first = realm.subjects().iterator().next();
		assertFalse(Wishes.mayAsk(realm, first, 9 * DAY), "two at once");
		first.wishIsOver(2 * DAY);
		assertFalse(Wishes.mayAsk(realm, first, 3 * DAY), "wants the next thing at once");
		assertTrue(Wishes.mayAsk(realm, first, 6 * DAY));
	}

	@Test
	void wishesAreSaved() {
		Realm realm = realm();
		Subject one = person(1);
		one.walkRoute(3);
		one.ask(new Wish(Wish.Kind.MOVE_IN, "Bram", new UUID(0, 2), 0.25, 77));
		realm.welcome(one);
		JsonElement saved = TestData.saved(realm);
		Subject loaded = TestData.loaded(saved).subject(one.id()).orElseThrow();
		assertEquals(one.wish(), loaded.wish());
		assertEquals(77, loaded.wishedAt());
		assertEquals(3, loaded.route(), "what stood there before is still read");
	}

	@Test
	void everyWishCanBePutIntoWordsByAnyone() {
		for (Wish.Kind kind : Wish.Kind.values()) {
			for (String voice : List.of("plain", "warm", "gruff", "grand", "shy")) {
				for (String occasion : List.of("wish", "wish_granted")) {
					var facts = new Facts().add("wish." + kind.key()).word("wish", "poppy").word("ruler", "Nic").add("voice." + voice).add("trait.idle");
					assertTrue(TestData.DATA.phrases().choose(occasion, facts, List.of(), new Random(1)).isPresent(), occasion + " " + kind + " " + voice);
				}
			}
		}
	}
}
