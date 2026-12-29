package com.vailor.kingdom.domain.work;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class WorkshopTest {
	private static final Craft BAKING = new Craft("crafting", List.of("table"), List.of("#bread"), List.of("cake"), 10, true, 20, false, "", "wheat");
	private static final Craft SMELTING = new Craft("smelting", List.of("furnace"), List.of("#ingots"), List.of(), 10, false, 20, true, "", "ore");
	private static final Formula BREAD = new Formula("bread", BAKING, "bread", 1, List.of(List.of("wheat"), List.of("wheat"), List.of("wheat")), true);
	private static final Formula CAKE = new Formula("cake", BAKING, "cake", 1, List.of(List.of("wheat"), List.of("egg", "blue_egg")), false);
	private static final Formula IRON = new Formula("iron", SMELTING, "iron", 1, List.of(List.of("ore", "raw_iron")), true);
	private static final Map<String, Integer> FUELS = Map.of("coal", 8);

	private static Workshop.Plan plan(Map<String, Integer> counts, Map<String, Integer> keeps, Formula... formulas) {
		return Workshop.next(List.of(formulas), new Stock(counts, keeps), FUELS);
	}

	@Test
	void makesOnlyAsMuchAsIsWantedAndThereIsMaterialFor() {
		var made = assertInstanceOf(Workshop.Make.class, plan(Map.of("wheat", 7, "bread", 2), Map.of(), BREAD));
		assertEquals(2, made.times());
		assertEquals(Map.of("wheat", 6), made.takes());
		made = assertInstanceOf(Workshop.Make.class, plan(Map.of("wheat", 300, "bread", 9), Map.of(), BREAD));
		assertEquals(1, made.times());
		var enough = assertInstanceOf(Workshop.Enough.class, plan(Map.of("wheat", 300, "bread", 10), Map.of(), BREAD));
		assertEquals(List.of(new Workshop.Kept("bread", 10, 10)), enough.kept(), "how much there is, and where they stop");
	}

	@Test
	void neverGoesBelowWhatTheRulerWantsKept() {
		var made = assertInstanceOf(Workshop.Make.class, plan(Map.of("wheat", 38), Map.of("wheat", 32), BREAD));
		assertEquals(Map.of("wheat", 6), made.takes());
		assertInstanceOf(Workshop.Lacks.class, plan(Map.of("wheat", 34), Map.of("wheat", 32), BREAD));
	}

	@Test
	void whatTheRulerAskedForComesFirstAndIsNotMadeOtherwise() {
		var goods = Map.of("wheat", 30, "egg", 4);
		assertEquals("bread", assertInstanceOf(Workshop.Make.class, plan(goods, Map.of(), CAKE, BREAD)).formula().makes());
		var cake = assertInstanceOf(Workshop.Make.class, plan(goods, Map.of("cake", 2), BREAD, CAKE));
		assertEquals("cake", cake.formula().makes());
		assertEquals(2, cake.times());
	}

	@Test
	void fuelIsCountedAndNotTakenTwice() {
		var made = assertInstanceOf(Workshop.Make.class, plan(Map.of("ore", 20, "coal", 1), Map.of(), IRON));
		assertEquals(8, made.times());
		assertEquals("coal", made.fuel());
		assertEquals(Map.of("ore", 8, "coal", 1), made.takes());
		assertEquals("coal", assertInstanceOf(Workshop.Lacks.class, plan(Map.of("ore", 20), Map.of(), IRON)).item());
	}

	@Test
	void saysWhatIsMissing() {
		var lacks = assertInstanceOf(Workshop.Lacks.class, plan(Map.of(), Map.of(), BREAD));
		assertEquals("wheat", lacks.item());
		assertEquals("wheat", lacks.craft().asks());
	}

	/** Whatever is in store, a plan takes no more than can be spared. */
	@Test
	void neverPlansWithMoreThanThereIs() {
		var random = new Random(3);
		for (int i = 0; i < 5000; i++) {
			var counts = Map.of("wheat", random.nextInt(40), "egg", random.nextInt(4), "blue_egg", random.nextInt(4), "ore", random.nextInt(9),
					"raw_iron", random.nextInt(9), "coal", random.nextInt(3), "bread", random.nextInt(12), "iron", random.nextInt(12));
			var keeps = Map.of("wheat", 1 + random.nextInt(20), "cake", 1 + random.nextInt(5), "coal", 1 + random.nextInt(2));
			var stock = new Stock(counts, keeps);
			if (Workshop.next(List.of(BREAD, CAKE, IRON), stock, FUELS) instanceof Workshop.Make made) {
				made.takes().forEach((item, amount) -> assertTrue(amount > 0 && amount <= stock.spare(item), made + " from " + stock));
				int needed = made.times() * made.formula().needs().size() + (made.fuel() == null ? 0 : (made.times() + 7) / 8);
				assertEquals(needed, made.takes().values().stream().mapToInt(Integer::intValue).sum());
			}
		}
	}
}
