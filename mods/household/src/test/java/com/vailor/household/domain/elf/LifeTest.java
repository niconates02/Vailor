package com.vailor.household.domain.elf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.household.domain.band.Haunt;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LifeTest {
	private static final Comfort GOOD = new Comfort(true, true, true);

	@Test
	void gladElvesWorkFasterAndNeglectedOnesNeverStop() {
		var glad = new Spirits(1, 1, 1);
		var neglected = new Spirits(0, 0, 0);
		assertTrue(glad.pace() > 1.1);
		assertTrue(neglected.pace() > 0.5);
		assertTrue(neglected.pace() < glad.pace() / 2 + 0.01);
		assertEquals(Spirits.Trouble.HUNGRY, neglected.trouble(true, GOOD));
	}

	/** Or one that nobody feeds would be as good as one that is fed. */
	@Test
	void aGoodBedDoesNotMakeUpForAnEmptyStomach() {
		assertEquals(new Spirits(0, 0, 0).pace(), new Spirits(0, 1, 1).pace());
		assertTrue(new Spirits(0.65, 1, 1).pace() > 1.1);
	}

	@Test
	void hungerComesSlowlyAndGoesNoLowerThanNothing() {
		Spirits after = Spirits.NEW_HERE;
		for (int i = 0; i < 10; i++) {
			after = after.after(Day.LENGTH, false);
		}
		assertEquals(0, after.food());
		assertEquals(0, after.rest());
		assertTrue(after.wantsToEat());
		assertFalse(after.fed(8).fed(5).wantsToEat());
	}

	@Test
	void oneNapRestsItFully() {
		assertEquals(1, new Spirits(1, 0, 1).after(Spirits.A_NAP, true).rest());
	}

	@Test
	void itSaysTheWorstThingFirst() {
		var well = new Spirits(1, 1, 1);
		assertEquals(Spirits.Trouble.NONE, well.trouble(true, GOOD));
		assertEquals(Spirits.Trouble.NO_HOME, well.trouble(false, Comfort.NONE));
		assertEquals(Spirits.Trouble.RAIN, well.trouble(true, Comfort.NONE));
		assertEquals(Spirits.Trouble.CRAMPED, well.trouble(true, new Comfort(true, true, false)));
		assertEquals(Spirits.Trouble.DARK, well.trouble(true, new Comfort(true, false, true)));
		assertEquals(Spirits.Trouble.TIRED, new Spirits(1, 0.1, 1).trouble(true, GOOD));
	}

	@Test
	void theHouseIsNeverAsleepAltogether() {
		for (int time = 0; time < Day.LENGTH; time += 10) {
			int asleep = 0;
			for (int shift = 0; shift < 3; shift++) {
				asleep += Day.isNapTime(time, shift) ? 1 : 0;
			}
			assertTrue(asleep <= 1, asleep + " asleep at " + time);
		}
		assertTrue(Day.isNapTime(5_000, -3) && Day.isNapTime(Day.LENGTH * 7L + 7_399, 0));
		assertFalse(Day.isNapTime(4_999, 0) || Day.isNapTime(7_400, 0));
	}

	@Test
	void whoeverIsCaughtIsSullenAndComesRoundByMealsAndANook() {
		var caught = new Spirits(1, 1, 1).caught();
		assertTrue(caught.mood() < 0.3 && caught.pace() < 0.85, caught + " is not sullen");
		assertTrue(caught.fed(5).fed(5).after(Spirits.A_NAP, true).livingIn(GOOD).pace() > 1.1);
		// Who was worse off before is not made better by it.
		assertEquals(0.1, new Spirits(0.1, 0.2, 0).caught().food());
	}

	@Test
	void looksAreRememberedAndUnknownOnesAreWornAsKnown() {
		var dice = new Random(4);
		var seen = new HashSet<Looks>();
		for (int i = 0; i < 100; i++) {
			Looks looks = Looks.any(Kind.values()[i % Kind.values().length], dice);
			assertEquals(looks, Looks.decode(looks.encode()));
			seen.add(looks);
		}
		assertTrue(seen.size() > 50);
		// Who was beet red with honeydew eyes in an older world is ashen now, and its eyes are clouded.
		assertEquals(new Looks(Looks.Skin.ASHEN, Looks.Eyes.CLOUDED, Looks.Cloth.QUILT), Looks.decode(5 | 5 << 8 | 4 << 16));
		assertEquals(new Looks(Looks.Skin.TAN, Looks.Eyes.AMBER, Looks.Cloth.FLOUR_SACK), Looks.decode(0));
		Looks.decode(-1);
		Looks.decode(Integer.MAX_VALUE);
	}

	@Test
	void theYoungTakeAfterBoth() {
		var dice = new Random(3);
		Looks one = new Looks(Looks.Skin.TAN, Looks.Eyes.AMBER, Looks.Cloth.QUILT), other = new Looks(Looks.Skin.BONE, Looks.Eyes.PEAT, Looks.Cloth.TEA_TOWEL);
		var seen = new HashSet<Looks>();
		for (int i = 0; i < 100; i++) {
			Looks child = Looks.childOf(one, other, dice);
			assertTrue((child.skin() == one.skin() || child.skin() == other.skin()) && (child.eyes() == one.eyes() || child.eyes() == other.eyes())
					&& (child.cloth() == one.cloth() || child.cloth() == other.cloth()));
			seen.add(child);
		}
		assertEquals(8, seen.size());
		for (int i = 0; i < 20; i++) {
			assertTrue(Set.of("Tob", "Hansy").contains(Names.childOf("Tansy", "Hob", dice, Set.of("Tansy", "Hob"))));
		}
		assertEquals("Tob", Names.childOf("Tansy", "Hob", dice, Set.of("Hansy")));
		// Players call them what they like.
		assertTrue(Names.ALL.contains(Names.childOf("Mr. 7", "Hob", dice, Set.of())));
		assertTrue(Names.ALL.contains(Names.childOf("", "", dice, Set.of())));
	}

	@Test
	void eachPeopleHasItsOwnLooks() {
		var dice = new Random(8);
		for (Kind kind : Kind.values()) {
			var skins = new HashSet<Looks.Skin>();
			for (int i = 0; i < 200; i++) {
				Looks looks = Looks.any(kind, dice);
				assertEquals(kind, looks.kind());
				assertEquals(kind, Looks.decode(looks.encode()).kind());
				assertEquals(kind, Looks.childOf(looks, Looks.any(kind, dice), dice).kind());
				skins.add(looks.skin());
			}
			assertTrue(skins.size() >= 3);
		}
		Looks pale = Looks.any(Kind.PALE, dice), common = Looks.any(Kind.COMMON, dice);
		var born = new HashSet<Looks>();
		for (int i = 0; i < 50; i++) {
			born.add(Looks.childOf(pale, common, dice));
		}
		assertEquals(Set.of(pale, common), born);
	}

	@Test
	void whoeverIsOfACaveComesInCaves() {
		for (Kind kind : Kind.values()) {
			assertEquals(kind.isOfCaves(), !Haunt.of(kind).isOpen(), kind + " comes to " + Haunt.of(kind));
		}
		assertEquals(Haunt.GEODE, Haunt.of(Kind.AMETHYST));
		// Saved in worlds by its place, so nobody may be put in between.
		assertEquals(new Looks(Looks.Skin.FLINT, Looks.Eyes.PEBBLE, Looks.Cloth.TORN_SACK), Looks.decode(18 | 10 << 8 | 13 << 16));
		assertEquals(new Looks(Looks.Skin.LILAC, Looks.Eyes.VIOLET, Looks.Cloth.CHECKED_RAG, Looks.Hair.WHITE_RING), Looks.decode(41 | 17 << 8 | 28 << 16 | 8 << 24));
	}

	@Test
	void allFourVoicesAreAbout() {
		var dice = new Random(7);
		var heard = new int[4];
		for (int i = 0; i < 4000; i++) {
			var who = new UUID(dice.nextLong(), dice.nextLong());
			heard[Voice.of(who).ordinal()]++;
			float grown = Voice.pitch(who, false);
			assertTrue(grown >= 0.92F && grown <= 1.081F && Voice.pitch(who, true) > 1.2F, "pitch " + grown);
		}
		for (int many : heard) {
			assertTrue(many > 850 && many < 1150, many + " of 4000");
		}
		assertEquals(Voice.Noise.UNHAPPY, Voice.mood(0.1F, dice));
		assertEquals(Voice.Noise.MUTTER, Voice.mood(0.5F, dice));
	}

	@Test
	void onlySomeOfTheCavesHaveHair() {
		var dice = new Random(12);
		for (Kind kind : Kind.values()) {
			int with = 0;
			for (int i = 0; i < 1000; i++) {
				with += Looks.any(kind, dice).hair() == Looks.Hair.NONE ? 0 : 1;
			}
			assertTrue(kind.isOfCaves() ? with > 430 && with < 640 : with == 0, with + " of a thousand of " + kind);
		}
	}

	@Test
	void onlyWhoIsContentAndHousedCourts() {
		assertNull(Family.objection(0, true, 0.8, 2));
		assertEquals(Family.No.RESTS, Family.objection(1, true, 0.8, 2));
		assertEquals(Family.No.NO_NOOK, Family.objection(0, false, 0.8, 2));
		assertEquals(Family.No.NOT_CONTENT, Family.objection(0, true, 0.5, 2));
		assertEquals(Family.No.HOUSE_FULL, Family.objection(0, true, 0.8, Family.MOST));
		assertTrue(Family.afterTreat(Family.CHILDHOOD) < Family.CHILDHOOD && Family.afterTreat(5) == 1);
	}

	@Test
	void namesAreNotSharedWhileThereAreOthers() {
		var dice = new Random(9);
		var taken = new HashSet<String>();
		for (int i = 0; i < 40; i++) {
			assertTrue(taken.add(Names.any(dice, taken)));
		}
		assertNotEquals("", Names.any(dice, taken));
	}
}
