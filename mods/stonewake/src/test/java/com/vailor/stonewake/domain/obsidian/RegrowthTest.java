package com.vailor.stonewake.domain.obsidian;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.stonewake.domain.Mending;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class RegrowthTest {
	@ParameterizedTest
	@EnumSource
	void eachSizeIsWholeAfterFiveMinutesAndNeverMoreThanWhole(Bulk bulk) {
		float full = (float) bulk.health(), health = 0;
		for (int ticks = 0; ticks < 5 * 60 * 20; ticks += Regrowth.EVERY) {
			assertTrue(health < full - 0.01F);
			health = Regrowth.after(health, full);
		}
		assertEquals(full, health, 0.01F);
		assertEquals(full, Regrowth.after(full, full));
	}

	@ParameterizedTest
	@EnumSource
	void aBlockOfObsidianIsToldFromWhatGrowsBack(Bulk bulk) {
		float full = (float) bulk.health();
		assertFalse(Regrowth.isMore(Regrowth.after(1, full) - 1, full));
		assertTrue(Regrowth.isMore(Mending.after(1, full, bulk.piecesToMend()) - 1, full));
	}
}
