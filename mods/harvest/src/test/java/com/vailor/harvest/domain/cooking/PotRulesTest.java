package com.vailor.harvest.domain.cooking;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PotRulesTest {
	private static boolean matches(List<Set<String>> wants, String... in) {
		return Matching.exact(wants.size(), in.length, (want, i) -> wants.get(want).contains(in[i]));
	}

	@Test
	void orderDoesNotMatterAndNothingMayBeMissingOrLeftOver() {
		List<Set<String>> soup = List.of(Set.of("tomato"), Set.of("tomato"), Set.of("onion"));
		assertTrue(matches(soup, "tomato", "tomato", "onion"));
		assertTrue(matches(soup, "onion", "tomato", "tomato"));
		assertFalse(matches(soup, "tomato", "onion"));
		assertFalse(matches(soup, "tomato", "onion", "onion"));
		assertFalse(matches(soup, "tomato", "tomato", "onion", "salt"));
	}

	@Test
	void aBroadWantGivesWayToANarrowOne() {
		List<Set<String>> stew = List.of(Set.of("beef", "cod"), Set.of("beef"));
		assertTrue(matches(stew, "beef", "cod"));
		assertTrue(matches(stew, "cod", "beef"));
		assertFalse(matches(stew, "cod", "cod"));
	}

	@Test
	void portionsNeverExceedIngredients() {
		assertEquals(2, Portions.ofRecipe(5, 2));
		assertEquals(3, Portions.ofRecipe(3, 5));
		for (int foods = 0; foods <= Portions.POT_SIZE; foods++) {
			for (int seasoning = 0; foods + seasoning <= Portions.POT_SIZE; seasoning++) {
				assertTrue(Portions.ofPlainStew(foods, seasoning) <= foods);
			}
		}
	}

	@Test
	void plainStewNeedsFoodAndAtLeastTwoThings() {
		assertEquals(0, Portions.ofPlainStew(0, 6), "salt soup is not soup");
		assertEquals(0, Portions.ofPlainStew(1, 0));
		assertEquals(1, Portions.ofPlainStew(1, 1));
		assertEquals(1, Portions.ofPlainStew(3, 0));
		assertEquals(3, Portions.ofPlainStew(6, 0));
	}
}
