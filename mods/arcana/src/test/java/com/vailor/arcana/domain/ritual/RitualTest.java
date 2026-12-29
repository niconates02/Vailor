package com.vailor.arcana.domain.ritual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RitualTest {
	private static final Offset NORTH = new Offset(0, 0, -3);
	private static final Offset EAST = new Offset(3, 0, 0);
	private static final Offset SOUTH = new Offset(0, 0, 3);
	private static final Offset CORNER = new Offset(2, 0, 2);
	private static final Requirement LIGHT = new Requirement("#t:lights");
	private static final Requirement BREAD = new Requirement("t:bread");
	private static final Requirement FOOD = new Requirement("#t:food");

	private static Ritual ritual(String id, Tier tier, Requirement... offerings) {
		return new Ritual(id, tier, layout(), List.of(offerings));
	}

	private static RitualLayout layout() {
		return new RitualLayout(new LinkedHashSet<>(List.of(NORTH, EAST, SOUTH)), Map.of(CORNER, LIGHT));
	}

	private static FakeSite completeSite() {
		return new FakeSite().pedestals(NORTH, EAST, SOUTH).block(CORNER, LIGHT);
	}

	@Test
	void readyWhenLayoutAndOfferingsAreComplete() {
		RitualReading reading = ritual("t:a", Tier.FIRST, BREAD)
				.read(completeSite().offer(EAST, BREAD), Attunement.NONE);
		assertTrue(reading.ready());
		assertEquals(Set.of(EAST), reading.usedPedestals());
	}

	@Test
	void reportsEverythingMissingAtOnce() {
		RitualReading reading = ritual("t:a", Tier.SECOND, BREAD, FOOD)
				.read(new FakeSite().pedestals(NORTH), Attunement.NONE);
		assertFalse(reading.ready());
		assertFalse(reading.attuned());
		assertEquals(List.of(EAST, SOUTH), reading.missingPedestals());
		assertEquals(Map.of(CORNER, LIGHT), reading.missingBlocks());
		assertEquals(List.of(BREAD, FOOD), reading.missingOfferings());
	}

	@Test
	void anItemThatFitsTwoRequirementsGoesWhereItIsNeeded() {
		// Bread counts as food. The first pedestal's bread must not be spent on "any food"
		// when the other pedestal holds food that is not bread.
		FakeSite site = completeSite().offer(NORTH, BREAD, FOOD).offer(EAST, FOOD);
		assertTrue(ritual("t:a", Tier.FIRST, FOOD, BREAD).read(site, Attunement.NONE).ready());
		assertTrue(ritual("t:a", Tier.FIRST, BREAD, FOOD).read(site, Attunement.NONE).ready());
	}

	@Test
	void oneItemNeverPaysForTwoRequirements() {
		RitualReading reading = ritual("t:a", Tier.FIRST, BREAD, BREAD)
				.read(completeSite().offer(NORTH, BREAD), Attunement.NONE);
		assertEquals(List.of(BREAD), reading.missingOfferings());
	}

	@Test
	void extraOfferingsAreLeftAlone() {
		RitualReading reading = ritual("t:a", Tier.FIRST, BREAD)
				.read(completeSite().offer(NORTH, FOOD).offer(EAST, BREAD), Attunement.NONE);
		assertEquals(Set.of(EAST), reading.usedPedestals());
	}

	@Test
	void picksAReadyRitualOverACloserLookingOne() {
		Ritual ready = ritual("t:z", Tier.FIRST, BREAD);
		Ritual locked = ritual("t:a", Tier.SECOND, BREAD);
		FakeSite site = completeSite().offer(NORTH, BREAD);
		assertEquals(ready, RitualReading.best(List.of(locked, ready), site, Attunement.NONE).orElseThrow().ritual());
	}

	@Test
	void picksTheReadyRitualThatUsesMostOfferings() {
		Ritual small = ritual("t:a", Tier.FIRST, BREAD);
		Ritual large = ritual("t:b", Tier.FIRST, BREAD, FOOD);
		FakeSite site = completeSite().offer(NORTH, BREAD).offer(EAST, FOOD);
		assertEquals(large, RitualReading.best(List.of(small, large), site, Attunement.NONE).orElseThrow().ritual());
	}

	@Test
	void rejectsRitualsThatCouldNeverWork() {
		assertThrows(IllegalArgumentException.class, () -> ritual("t:a", Tier.FIRST));
		assertThrows(IllegalArgumentException.class, () -> ritual("t:a", Tier.FIRST, BREAD, BREAD, BREAD, BREAD));
		assertThrows(IllegalArgumentException.class,
				() -> new RitualLayout(new LinkedHashSet<>(List.of(Offset.ALTAR)), Map.of()));
		assertThrows(IllegalArgumentException.class,
				() -> new RitualLayout(new LinkedHashSet<>(List.of(CORNER)), Map.of(CORNER, LIGHT)));
		assertThrows(IllegalArgumentException.class, () -> new Requirement("bread"));
	}
}
