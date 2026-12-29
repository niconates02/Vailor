package com.vailor.wilds.domain.forest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.forest.Pilfering.Store;
import org.junit.jupiter.api.Test;

class PilferingTest {
	@Test
	void opensOnlyWhatAPlayerCouldOpenAndNobodyWatches() {
		assertTrue(Pilfering.canOpen(new Store(false, false, false, false)));
		assertFalse(Pilfering.canOpen(new Store(true, false, false, false)), "locked");
		assertFalse(Pilfering.canOpen(new Store(false, true, false, false)), "blocked");
		assertFalse(Pilfering.canOpen(new Store(false, false, true, false)), "unopened treasure");
		assertFalse(Pilfering.canOpen(new Store(false, false, false, true)), "guarded");
	}

	@Test
	void takesOnlyPlainFood() {
		assertTrue(Pilfering.canTake(true, false, false));
		assertFalse(Pilfering.canTake(false, false, false), "not food");
		assertFalse(Pilfering.canTake(true, true, false), "named or enchanted");
		assertFalse(Pilfering.canTake(true, false, true), "rare");
	}
}
