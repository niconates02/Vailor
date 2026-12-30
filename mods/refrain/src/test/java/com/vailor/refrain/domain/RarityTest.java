package com.vailor.refrain.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class RarityTest {
	private static final int DAYS = 20_000;
	private final RandomGenerator dice = new java.util.SplittableRandom(7);

	private Map<Color, Double> aDay(Haunt haunt) {
		Map<Color, Double> came = new EnumMap<>(Color.class);
		for (int i = 0; i < DAYS * (Rarity.A_DAY / Rarity.THROWN_EVERY); i++) {
			haunt.thrown(dice).ifPresent(color -> came.merge(color, 1.0 / DAYS, Double::sum));
		}
		return came;
	}

	@Test
	void eachColorLivesInOnePlace() {
		assertEquals(List.of(Color.GREEN), Haunt.LUSH_CAVES.colors());
		assertEquals(List.of(Color.RED, Color.ORANGE, Color.PINK), Haunt.DAPPLED_FOREST.colors());
		assertEquals(List.of(Color.YELLOW), Haunt.FLOWERS.colors());
		assertEquals(List.of(Color.GRAY), Haunt.CAVES.colors());
	}

	@Test
	void theyComeAsOftenAsWritten() {
		for (Haunt haunt : Haunt.values()) {
			Map<Color, Double> came = aDay(haunt);
			assertEquals(haunt.colors().size(), came.size());
			came.forEach((color, often) -> assertEquals(Rarity.aDay(color), often, Rarity.aDay(color) * .1, color + " in " + haunt));
		}
	}

	@Test
	void greenIsTheEasiestAndPinkTheRarest() {
		assertTrue(Arrays.stream(Color.values()).allMatch(color -> color == Color.GREEN || color == Color.GRAY || Rarity.GREEN_A_DAY > 5 * Rarity.aDay(color)));
		assertTrue(Arrays.stream(Color.values()).allMatch(color -> color == Color.PINK || Rarity.PINK_A_DAY < Rarity.aDay(color)));
		assertTrue(Rarity.GRAY_A_DAY < Rarity.GREEN_A_DAY);
		assertEquals(Rarity.RED_A_DAY, Rarity.ORANGE_A_DAY);
		// A fifth of red and orange together, as the days in the brief have it.
		assertEquals(.2, Rarity.PINK_A_DAY / (Rarity.RED_A_DAY + Rarity.ORANGE_A_DAY), .02);
	}

	@Test
	void mostlyOneNowAndThenTwoNeverMore() {
		int[] sizes = new int[4];
		for (int i = 0; i < 80_000; i++) {
			sizes[Haunt.party(0, dice)]++;
		}
		assertEquals(0, sizes[0] + sizes[3]);
		assertEquals(80_000.0 / Rarity.COMPANY, sizes[2], 500);
		for (int i = 0; i < 1000; i++) {
			assertTrue(Haunt.party(1, dice) == 1);
			assertEquals(0, Haunt.party(2, dice));
			assertEquals(0, Haunt.party(5, dice));
		}
	}

	@Test
	void leavesOnlyWhenItIsNobodysAndLongAlone() {
		assertEquals(Stay.LEAVES, Stay.of(false, false, 100, 100 + Rarity.WAITS));
		assertEquals(Stay.WAITS, Stay.of(false, false, 100, 99 + Rarity.WAITS));
		assertEquals(Stay.SEEN, Stay.of(false, true, 0, 1_000_000));
		assertEquals(Stay.BELONGS, Stay.of(true, false, 0, 1_000_000));
		assertEquals(Stay.WAITS, Stay.of(false, false, 1_000_000, 0));
	}

	@Test
	void colorsAreFoundByTheNameTheyAreSavedUnder() {
		assertEquals(List.of("green", "red", "orange", "pink", "yellow", "gray"), Arrays.stream(Color.values()).map(Color::id).toList());
		assertEquals(Optional.of(Color.PINK), Color.of("pink"));
		assertEquals(Optional.empty(), Color.of("blue"));
		assertEquals(Optional.empty(), Color.of("PINK"));
	}
}
