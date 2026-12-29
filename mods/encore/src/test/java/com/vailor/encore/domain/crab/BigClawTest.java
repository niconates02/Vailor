package com.vailor.encore.domain.crab;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BigClawTest {
	@Test
	void aClawGrowsBackInTwoSteps() {
		BigClaw claw = BigClaw.droppedAt(1000);
		assertEquals(BigClaw.Size.NONE, claw.size(1000));
		assertEquals(BigClaw.Size.SMALL, claw.size(1000 + BigClaw.GROWS_FOR / 2));
		assertEquals(BigClaw.Size.WHOLE, claw.size(1000 + BigClaw.GROWS_FOR));
		assertEquals(BigClaw.Size.WHOLE, BigClaw.WHOLE.size(0));
	}
}
