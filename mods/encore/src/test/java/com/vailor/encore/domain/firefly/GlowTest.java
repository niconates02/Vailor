package com.vailor.encore.domain.firefly;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GlowTest {
	@Test
	void litByNightAndNotByDay() {
		assertTrue(Glow.isLit(4));
		assertFalse(Glow.isLit(15));
	}

	@Test
	void aSwarmIsNeverAllDarkNorAllLit() {
		for (int age = 0; age < 2000; age++) {
			int lit = 0;
			for (int light = 0; light < Glow.LIGHTS; light++) {
				float glow = Glow.of(light, age);
				assertTrue(glow >= 0 && glow <= 1);
				lit += glow > 0.3F ? 1 : 0;
			}
			assertTrue(lit > 0 && lit < Glow.LIGHTS, lit + " lit at " + age);
		}
	}
}
