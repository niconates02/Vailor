package com.vailor.harvest.domain.cooking;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class MenuTest {
	/** Hunger plus saturation of vanilla's golden carrot, the best everyday food there. */
	private static final float GOLDEN_CARROT = 6 + 14.4F;

	private static float worth(Dish dish) {
		return dish.nourishment().hunger() + dish.nourishment().saturation();
	}

	@Test
	void theMenuIsLongAndEveryFamilyHasSomething() {
		assertTrue(Menu.DISHES.size() >= 40);
		assertEquals(Menu.DISHES.size(), Menu.DISHES.stream().map(Dish::id).distinct().count());
		for (Family family : Family.values()) {
			assertTrue(Menu.of(family).size() >= 4, family.name());
		}
	}

	@Test
	void aProperMealBeatsAGoldenCarrot() {
		for (Family family : Set.of(Family.ROASTS, Family.PIES)) {
			assertTrue(Menu.of(family).stream().anyMatch(dish -> worth(dish) > GOLDEN_CARROT), family.name());
		}
		assertTrue(Menu.of(Family.ROASTS).stream().filter(dish -> worth(dish) > GOLDEN_CARROT).count() >= 5);
	}

	@Test
	void everyPurposeHasSeveralFamiliesToChooseFrom() {
		for (Purpose purpose : Purpose.values()) {
			Set<Family> families = Menu.DISHES.stream().filter(dish -> dish.purpose() == purpose).map(Dish::family)
					.collect(Collectors.toSet());
			assertTrue(families.size() >= 4, purpose + " only in " + families);
			assertTrue(purpose.seconds() <= 90, "benefits stay short");
		}
	}

	@Test
	void preservesStayUsefulButModest() {
		for (Dish dish : Menu.DISHES) {
			assertEquals(dish.family() != Family.PRESERVES, dish.growsDull(), dish.id());
			if (dish.family() == Family.PRESERVES) {
				assertTrue(worth(dish) < GOLDEN_CARROT * 0.75F, dish.id());
				assertEquals(Purpose.NONE, dish.purpose(), dish.id());
			}
		}
	}

	@Test
	void plainStewIsWorseThanEveryRealSoup() {
		Dish plain = Menu.find(Menu.PLAIN_STEW).orElseThrow();
		Menu.of(Family.SOUPS).stream().filter(dish -> dish != plain).forEach(dish -> assertTrue(worth(dish) > worth(plain), dish.id()));
	}

	@Test
	void aFeastServesSixAndNoMore() {
		FeastTable table = new FeastTable(0);
		assertTrue(table.isUntouched());
		int served = 1;
		while (!table.isLastServing()) {
			table = table.serve();
			assertFalse(table.isUntouched());
			served++;
		}
		assertEquals(6, served);
		assertThrows(IllegalArgumentException.class, table::serve);
	}
}
