package com.vailor.wilds.plants.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.plants.domain.BurnSalve.Treatment;
import org.junit.jupiter.api.Test;

class BurnSalveTest {
	@Test
	void aBurningPatientIsPutOutAndHeals() {
		Treatment treatment = BurnSalve.treat(true, 0);
		assertTrue(treatment.putsOutFire());
		assertTrue(treatment.healingTicks() > 0);
	}

	@Test
	void aFreshBurnHealsLongerThanOneStillBurning() {
		Treatment treatment = BurnSalve.treat(false, BurnSalve.FRESH_BURN_TICKS);
		assertFalse(treatment.putsOutFire());
		assertTrue(treatment.healingTicks() > BurnSalve.treat(true, 0).healingTicks());
	}

	@Test
	void oldBurnsAndOtherWoundsAreNotTreated() {
		assertEquals(Treatment.NONE, BurnSalve.treat(false, BurnSalve.FRESH_BURN_TICKS + 1));
		assertEquals(Treatment.NONE, BurnSalve.treat(false, -1));
		assertFalse(Treatment.NONE.helps());
	}
}
