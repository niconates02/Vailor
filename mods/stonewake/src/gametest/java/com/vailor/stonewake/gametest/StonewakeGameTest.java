package com.vailor.stonewake.gametest;

import com.vailor.stonewake.StonewakeMod;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;

public final class StonewakeGameTest {
	@GameTest
	public void loads(GameTestHelper helper) {
		helper.assertTrue(FabricLoader.getInstance().isModLoaded(StonewakeMod.MOD_ID), "the mod is not loaded");
		helper.succeed();
	}
}
