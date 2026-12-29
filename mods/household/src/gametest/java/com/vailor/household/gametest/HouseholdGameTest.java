package com.vailor.household.gametest;

import com.vailor.household.HouseholdMod;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;

public final class HouseholdGameTest {
	@GameTest
	public void loads(GameTestHelper helper) {
		helper.assertTrue(FabricLoader.getInstance().isModLoaded(HouseholdMod.MOD_ID), "household should be loaded");
		helper.succeed();
	}
}
