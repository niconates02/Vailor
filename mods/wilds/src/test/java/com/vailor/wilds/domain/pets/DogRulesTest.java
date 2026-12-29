package com.vailor.wilds.domain.pets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.Spot;
import java.util.EnumSet;
import java.util.Set;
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

	@Test
	void everyBreedLivesSomewhereAndMountainDogsInTheCold() {
		Set<Strays.Breed> met = EnumSet.noneOf(Strays.Breed.class);
		int mountainDogsInTheCold = 0;
		for (int i = 0; i < 100; i++) {
			met.add(Strays.breed(0.8F, i / 100F));
			mountainDogsInTheCold += Strays.breed(0, i / 100F) == Strays.Breed.MOUNTAIN_DOG ? 1 : 0;
		}
		assertEquals(EnumSet.allOf(Strays.Breed.class), met);
		assertTrue(mountainDogsInTheCold > 50);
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
