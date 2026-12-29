package com.vailor.core.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;

public final class CoreGameTest {
	@GameTest
	public void modLoadsInARealServer(GameTestHelper helper) {
		if (!FabricLoader.getInstance().isModLoaded("vailor_core")) {
			throw new IllegalStateException("vailor_core is not loaded");
		}
		helper.succeed();
	}
}
