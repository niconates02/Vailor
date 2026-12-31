package com.vailor.wilds.domain.pets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.Spot;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class DogRulesTest {
	private static final Spot SHEPHERD = new Spot(0, 64, 0);

	@Test
	void theDogGoesToTheFarSide() {
		Spot behind = Herding.behind(new Spot(10, 64, 0), SHEPHERD);
		assertEquals(10 + Herding.BEHIND, behind.x(), 1e-9);
		assertEquals(0, behind.z(), 1e-9);
	}

	@Test
	void onlyADogAtItsBackDrivesAnAnimal() {
		Spot sheep = new Spot(10, 64, 0);
		assertTrue(Herding.drives(new Spot(12, 64, 0), sheep, SHEPHERD));
		assertFalse(Herding.drives(new Spot(8, 64, 0), sheep, SHEPHERD));
		assertFalse(Herding.drives(new Spot(10 + Herding.PRESSURE + 1, 64, 0), sheep, SHEPHERD));
	}

	@Test
	void anAnimalOnTopOfTheShepherdHasNoFarSide() {
		assertEquals(SHEPHERD, Herding.behind(SHEPHERD, SHEPHERD));
		assertTrue(Herding.isBrought(SHEPHERD, SHEPHERD));
	}

	@Test
	void aVillageFeedsFewStrays() {
		assertTrue(Strays.isRoomForOne(Strays.STRAYS - 1, Strays.STRAYS - 1));
		assertFalse(Strays.isRoomForOne(Strays.STRAYS, Strays.STRAYS));
		assertFalse(Strays.isRoomForOne(0, Strays.DOGS));
	}

	private static Map<Strays.Breed, Integer> outOfAHundred(float temperature) {
		Map<Strays.Breed, Integer> met = new EnumMap<>(Strays.Breed.class);
		for (int i = 0; i < 100; i++) {
			met.merge(Strays.breed(temperature, (i + 0.5F) / 100), 1, Integer::sum);
		}
		return met;
	}

	@Test
	void everyBreedLivesSomewhereAndEachWhereItSuits() {
		Map<Strays.Breed, Integer> cold = outOfAHundred(0);
		Map<Strays.Breed, Integer> mild = outOfAHundred(0.8F);
		Map<Strays.Breed, Integer> hot = outOfAHundred(2);
		for (Strays.Climate climate : Strays.Climate.values()) {
			assertEquals(100, Stream.of(Strays.Breed.values()).mapToInt(breed -> breed.share(climate)).sum(), climate.name());
		}
		Set<Strays.Breed> met = EnumSet.copyOf(cold.keySet());
		met.addAll(mild.keySet());
		met.addAll(hot.keySet());
		assertEquals(EnumSet.allOf(Strays.Breed.class), met);
		assertTrue(cold.get(Strays.Breed.MOUNTAIN_DOG) + cold.get(Strays.Breed.HUSKY) > 60);
		assertFalse(mild.containsKey(Strays.Breed.HUSKY) || hot.containsKey(Strays.Breed.HUSKY));
		assertEquals(Strays.Breed.GREYHOUND, hot.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey());
	}

	@Test
	void theEdgesOfTheDrawAreDogsToo() {
		assertEquals(Strays.Breed.SHEEPDOG, Strays.breed(0.8F, 0));
		assertEquals(Strays.Breed.GREYHOUND, Strays.breed(2, 0.99999F));
	}

	// ---- The guard ----

	private static Guarding.Answer guards(double toHome, float health, boolean dangerous, float own) {
		return Guarding.answer(new Guarding.Intruder(toHome, health, dangerous), 12, own);
	}

	@Test
	void aWatchdogFightsWhatItCanBeatAtHome() {
		assertEquals(Guarding.Answer.FIGHT, guards(5, 20, false, 1));
		assertEquals(Guarding.Answer.BARK, guards(5, 20, true, 1));
		assertEquals(Guarding.Answer.BARK, guards(5, 100, false, 1));
		assertEquals(Guarding.Answer.BARK, guards(14, 20, false, 1));
		assertEquals(Guarding.Answer.BARK, guards(5, 20, false, 0.2F));
		assertEquals(Guarding.Answer.IGNORE, guards(17, 20, false, 1));
	}

	// ---- Tricks ----

	@Test
	void threeTreatsTeachATrickForGood() {
		Training training = new Training();
		for (int i = 0; i < Training.LESSONS; i++) {
			assertEquals(Trick.SIT, training.ask());
			assertTrue(training.obeys(Trick.SIT, 0));
			training.performed(Trick.SIT, 100);
			assertTrue(training.deservesTreat(120));
			assertEquals(Trick.SIT, training.reward());
			assertFalse(training.deservesTreat(120), "one treat each time");
		}
		assertTrue(training.knows(Trick.SIT));
		assertTrue(training.obeys(Trick.SIT, 0.999F));
		assertEquals(Trick.GIVE_PAW, training.ask(), "on to the next");
		assertTrue(Training.of(training.rewards()).knows(Trick.SIT));
	}

	@Test
	void aTreatTooLateIsJustAMeal() {
		Training training = new Training();
		training.ask();
		training.obeys(Trick.SIT, 0);
		training.performed(Trick.SIT, 100);
		assertFalse(training.deservesTreat(100 + Trick.SIT.ticks() + Training.REMEMBERS_FOR));
		assertFalse(new Training().deservesTreat(0));
	}

	@Test
	void whatItDidNotUnderstandIsAskedAgainAndWhatWasNotRewardedIsNot() {
		Training training = new Training();
		assertFalse(training.obeys(training.ask(), 0.9F));
		assertEquals(Trick.SIT, training.ask());
		assertTrue(training.obeys(Trick.SIT, 0.1F));
		assertEquals(Trick.GIVE_PAW, training.ask());
	}

	@Test
	void itGetsSurerWithEveryTreat() {
		assertFalse(new Training().obeys(Trick.SPEAK, 0.6F));
		assertTrue(Training.of(List.of(0, 0, 0, 0, 1)).obeys(Trick.SPEAK, 0.6F));
		assertEquals(Training.LESSONS, Training.of(List.of(99)).rewards(Trick.SIT), "a broken file does no harm");
	}

	@Test
	void aThrownStickIsWorthARunAtOnce() {
		Fetching.Lying stick = new Fetching.Lying(6, 6, Double.MAX_VALUE, true);
		assertTrue(Fetching.isWorthIt(stick, Fetching.Manners.PLAYFUL));
		assertFalse(Fetching.isWorthIt(stick));
	}

	@Test
	void aHoundLeadsButDoesNotRunAway() {
		assertFalse(Scent.waits(false, Scent.WAITS_AT));
		assertTrue(Scent.waits(false, Scent.WAITS_AT + 1));
		assertTrue(Scent.waits(true, Scent.GOES_ON_AT + 1));
		assertFalse(Scent.waits(true, Scent.GOES_ON_AT));
		assertFalse(Scent.isWorthFollowing(Scent.IN_PLAIN_SIGHT));
		assertFalse(Scent.isWorthFollowing(Scent.SMELLS + 1));
	}
}
