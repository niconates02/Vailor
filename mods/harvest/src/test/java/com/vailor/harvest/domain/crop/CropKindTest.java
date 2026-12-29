package com.vailor.harvest.domain.crop;

import static org.junit.jupiter.api.Assertions.*;

import com.vailor.harvest.domain.Fertility;
import com.vailor.harvest.domain.Soil;
import com.vailor.harvest.domain.SoilQuality;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CropKindTest {
	private static final float PLAINS = 0.8F;
	private static final float DESERT = 2.0F;
	private static final float TAIGA = 0.25F;

	private static float chance(CropKind kind, float temperature, boolean watered, int companions) {
		return kind.growthChance(new GrowingConditions(temperature, watered, companions));
	}

	@ParameterizedTest
	@EnumSource
	void richerSoilNeverGivesLessAndEvenBarrenSoilGivesSomething(CropKind kind) {
		int last = 1;
		for (SoilQuality quality : SoilQuality.values()) {
			assertTrue(kind.yield(quality).produce() >= last, kind + " on " + quality);
			assertTrue(kind.yield(quality).seeds() >= 1, "a field can always be replanted");
			last = kind.yield(quality).produce();
		}
		assertTrue(kind.yield(SoilQuality.RICH).produce() > kind.yield(SoilQuality.BARREN).produce());
	}

	@ParameterizedTest
	@EnumSource
	void badConditionsSlowGrowthButNeverStopIt(CropKind kind) {
		float worst = Math.min(chance(kind, -1, false, 0), chance(kind, DESERT, false, 0));
		assertTrue(worst > 0);
		assertTrue(worst < chance(kind, 1.0F, true, 8) || kind == CropKind.CABBAGE);
	}

	@Test
	void eachCropWantsItsOwnCountry() {
		assertTrue(chance(CropKind.CABBAGE, TAIGA, true, 0) > chance(CropKind.CABBAGE, DESERT, true, 0));
		assertTrue(chance(CropKind.CHILLI, DESERT, true, 0) > chance(CropKind.CHILLI, PLAINS, true, 0));
		assertTrue(chance(CropKind.TOMATO, PLAINS, true, 0) > chance(CropKind.TOMATO, TAIGA, true, 0));
		assertTrue(chance(CropKind.TOMATO, PLAINS, true, 0) > chance(CropKind.TOMATO, DESERT, true, 0));
		assertEquals(chance(CropKind.ONION, TAIGA, true, 0), chance(CropKind.ONION, DESERT, true, 0));
	}

	@Test
	void cornWantsCompanyAndRiceNeverDries() {
		assertTrue(chance(CropKind.CORN, PLAINS, true, 2) > chance(CropKind.CORN, PLAINS, true, 1));
		assertEquals(chance(CropKind.CORN, PLAINS, true, 2), chance(CropKind.CORN, PLAINS, true, 8));
		assertEquals(chance(CropKind.RICE, PLAINS, true, 0), chance(CropKind.RICE, PLAINS, false, 0));
		assertTrue(chance(CropKind.ONION, PLAINS, true, 0) > chance(CropKind.ONION, PLAINS, false, 0));
	}

	@Test
	void cropsTakeDifferentAmountsFromTheSoilAndPickingLeavesItPlanted() {
		Soil field = Soil.natural(0).planted(0);
		assertEquals(50, field.harvested(0, CropKind.ONION.soilCost()).fertility(0).points());
		assertEquals(30, field.harvested(0, CropKind.CORN.soilCost()).fertility(0).points());
		assertFalse(field.harvested(0, CropKind.CORN.soilCost()).planted());

		Soil picked = field.picked(0, CropKind.TOMATO.soilCost());
		assertEquals(48, picked.fertility(0).points());
		assertTrue(picked.planted());
		assertEquals(48, picked.fertility(Long.MAX_VALUE / 2).points(), "a standing plant gives the soil no rest");
		assertEquals(0, new Soil(new Fertility(3), 0, true).picked(0, 12).fertility(0).points());
	}
}
