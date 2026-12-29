package com.vailor.machina.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.machina.domain.wood.Cut;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CutTest {
	/** What the game's own recipes give for one crafting. */
	private static final Map<Cut, Integer> BY_HAND = Map.of(Cut.PLANKS, 4, Cut.SLABS, 6, Cut.STAIRS, 4, Cut.STICKS, 4);

	@Test
	void aLogGivesSixPlanksAndABambooBlockThree() {
		assertEquals(6, Cut.PLANKS.gives(4));
		assertEquals(3, Cut.PLANKS.gives(2));
	}

	@Test
	void slabsAndStairsUseEveryPlankExactly() {
		assertEquals(Cut.SLABS.takes() * 1.0, Cut.SLABS.gives(6) * 0.5);
		assertEquals(Cut.STAIRS.takes() * 1.0, Cut.STAIRS.gives(4) * 0.75);
	}

	@Test
	void nothingIsWorseThanByHand() {
		BY_HAND.forEach((cut, gives) -> assertTrue(
				(double) cut.gives(gives) / cut.takes() >= (double) gives / cut.handTakes(), cut + " wastes wood"));
	}

	@Test
	void theSettingsGoRound() {
		Cut cut = Cut.PLANKS;
		for (int i = 0; i < Cut.values().length; i++) {
			cut = cut.next();
		}
		assertEquals(Cut.PLANKS, cut);
	}
}
