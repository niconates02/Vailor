package com.vailor.wilds.domain.dappled;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WedgeTest {
	@Test
	void theLeaderIsAtThePoint() {
		assertEquals(0, Wedge.of(0).back());
		assertEquals(0, Math.abs(Wedge.of(0).left()));
		assertThrows(IllegalArgumentException.class, () -> Wedge.of(-1));
	}

	@Test
	void bothArmsAreAlikeAndNobodySharesAPlace() {
		Set<Wedge.Place> taken = new HashSet<>();
		for (int number = 1; number < 12; number += 2) {
			Wedge.Place left = Wedge.of(number);
			Wedge.Place right = Wedge.of(number + 1);
			assertEquals(left.back(), right.back());
			assertEquals(left.left(), -right.left());
			assertTrue(left.back() > Wedge.of(number - 1).back());
			assertTrue(taken.add(left) && taken.add(right));
		}
	}
}
