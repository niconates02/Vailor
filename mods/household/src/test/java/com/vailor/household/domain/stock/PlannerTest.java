package com.vailor.household.domain.stock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.household.domain.chore.Snag;
import com.vailor.household.domain.stock.Planner.Order;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PlannerTest {
	private static List<List<String>> of(String... items) {
		return Arrays.stream(items).map(item -> List.of(item.split("\\|"))).toList();
	}

	private static List<List<String>> many(int count, String item) {
		return Collections.nCopies(count, List.of(item));
	}

	private static final Order TORCHES = new Order(of("coal|charcoal", "stick"), "torch", 4, 64, 10);
	private static final Order STICKS = new Order(of("planks", "planks"), "stick", 4, 16, 16);
	private static final Order PLANKS = new Order(of("log"), "planks", 4, 32, 32);

	@Test
	void makesWhatIsMissingAndNoMoreThanNeeded() {
		var plan = new Planner(List.of(TORCHES), Map.of("coal", 50, "stick", 50)).plan(0);
		assertTrue(plan.isWork());
		assertEquals(14, plan.times());
		assertEquals(List.of("coal", "stick"), plan.squares());
	}

	@Test
	void usesWhatElseWillDo() {
		assertEquals(List.of("charcoal", "stick"), new Planner(List.of(TORCHES), Map.of("charcoal", 1, "stick", 9)).plan(0).squares());
		assertEquals(1, new Planner(List.of(TORCHES), Map.of("charcoal", 1, "stick", 9)).plan(0).times());
	}

	@Test
	void enoughIsEnough() {
		assertEquals(Snag.Why.ENOUGH, new Planner(List.of(STICKS), Map.of("planks", 99)).plan(0).why());
	}

	@Test
	void whatIsMissingIsMadeFirstHoweverFarBack() {
		var orders = List.of(TORCHES, STICKS, PLANKS);
		var plan = new Planner(orders, Map.of("coal", 9, "log", 7)).plan(0);
		assertEquals(2, plan.order());
		plan = new Planner(orders, Map.of("coal", 9, "log", 6, "planks", 4)).plan(0);
		assertEquals(1, plan.order());
		plan = new Planner(orders, Map.of("coal", 9, "log", 6, "planks", 2, "stick", 4)).plan(0);
		assertEquals(0, plan.order());
	}

	@Test
	void whatNobodyCanMakeIsNamed() {
		var plan = new Planner(List.of(TORCHES, STICKS, PLANKS), Map.of("coal", 9)).plan(0);
		assertEquals(Snag.Why.LACKING, plan.why());
		assertEquals("log", plan.lacking());
		assertEquals(0, plan.order());
	}

	@Test
	void everythingGoingRoundIsNoticed() {
		var ingots = new Order(of("block"), "ingot", 9, 64, 0);
		var blocks = new Order(many(9, "ingot"), "block", 1, 5, 0);
		var plan = new Planner(List.of(ingots, blocks), Map.of()).plan(0);
		assertEquals(Snag.Why.GOES_ROUND, plan.why());
		assertEquals("ingot", plan.lacking());
		assertEquals(Snag.Why.GOES_ROUND, new Planner(List.of(new Order(of("egg"), "egg", 2, 9, 0)), Map.of()).plan(0).why());
	}

	/** Blocks from ingots and ingots from blocks, for ever, would be work without end. */
	@Test
	void twoOrdersMadeFromEachOtherComeToRest() {
		var stock = new HashMap<>(Map.of("ingot", 100, "block", 0));
		int crafts = 0;
		for (int day = 0; day < 200; day++) {
			boolean idle = true;
			for (int i = 0; i < 2; i++) {
				var orders = List.of(new Order(of("block"), "ingot", 9, 64, stock.get("ingot")), new Order(many(9, "ingot"), "block", 1, 5, stock.get("block")));
				var plan = new Planner(orders, stock).plan(i);
				if (plan.isWork()) {
					idle = false;
					Order made = orders.get(plan.order());
					plan.squares().forEach(item -> stock.merge(item, -plan.times(), Integer::sum));
					stock.merge(made.result(), made.each() * plan.times(), Integer::sum);
					crafts++;
				}
			}
			if (idle) {
				break;
			}
		}
		assertTrue(crafts < 10, crafts + " crafts");
		assertTrue(stock.get("ingot") >= 64);
		assertEquals(4, stock.get("block"));
	}

	@Test
	void nothingIsUsedTwice() {
		var ladder = new Order(many(7, "stick"), "ladder", 3, 30, 0);
		assertFalse(new Planner(List.of(ladder), Map.of("stick", 6)).plan(0).isWork());
		assertEquals(2, new Planner(List.of(ladder), Map.of("stick", 20)).plan(0).times());
	}

	@Test
	void oneRoundIsNeverEndless() {
		assertEquals(Planner.MOST_AT_ONCE, new Planner(List.of(new Order(of("log"), "planks", 4, 9999, 0)), Map.of("log", 9999)).plan(0).times());
	}
}
