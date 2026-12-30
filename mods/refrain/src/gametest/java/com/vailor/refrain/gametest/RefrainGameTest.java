package com.vailor.refrain.gametest;

import com.vailor.refrain.RefrainMod;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;

public final class RefrainGameTest {
	@GameTest
	public void loads(GameTestHelper helper) {
		helper.assertTrue(FabricLoader.getInstance().isModLoaded(RefrainMod.MOD_ID), "the mod is not loaded");
		helper.succeed();
	}
}
