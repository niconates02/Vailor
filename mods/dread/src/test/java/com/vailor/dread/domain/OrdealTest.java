package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OrdealTest {
	private final Ordeal ordeal = new Ordeal();

	private Set<Horror> quiet(int seconds) {
		Set<Horror> last = Set.of();
		for (int i = 0; i < seconds; i++) {
			last = ordeal.pass(Map.of(), 1);
		}
		return last;
	}

	@Test
	void itIsOverWhenNothingMoreComesOfIt() {
		ordeal.pass(Map.of(Horror.TARRIER, 5.0), 1);
		assertEquals(Set.of(), quiet(14));
		assertEquals(Set.of(Horror.TARRIER), quiet(1));
		assertEquals(Set.of(), quiet(60));
	}

	@Test
	void aShapeInTheDistanceIsNoMeeting() {
		ordeal.pass(Map.of(Horror.TARRIER, 17.0), 1);
		assertEquals(Set.of(), quiet(15));
	}

	@Test
	void itIsNotOverWhileItComesBackOrFollowsFromAfar() {
		ordeal.pass(Map.of(Horror.SEMBLANT, 5.0), 1);
		quiet(10);
		ordeal.pass(Map.of(Horror.SEMBLANT, 30.0), 1);
		assertEquals(Set.of(), quiet(14));
		assertEquals(Set.of(Horror.SEMBLANT), quiet(1));
	}

	@Test
	void eachIsCountedForItself() {
		ordeal.pass(Map.of(Horror.SEMBLANT, 5.0, Horror.UNDERMIRE, 3.0), 1);
		for (int i = 0; i < 14; i++) {
			ordeal.pass(Map.of(Horror.UNDERMIRE, 3.0), 1);
		}
		assertEquals(Set.of(Horror.SEMBLANT), ordeal.pass(Map.of(Horror.UNDERMIRE, 3.0), 1));
	}
}
