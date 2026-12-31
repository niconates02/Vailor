package com.vailor.wilds.dryland.gametest;

import com.vailor.wilds.dryland.domain.Sandstorm;
import com.vailor.wilds.dryland.infrastructure.Sandstorms;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;

/** The tests stand in a desert. No storm may come up there and send the animals of other tests to rest. */
public final class CalmSkies implements ModInitializer {
	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> calm(server.overworld()));
	}

	static void calm(ServerLevel level) {
		Sandstorms.set(level, new Sandstorm(Long.MAX_VALUE / 2, Sandstorm.SHORTEST));
	}
}
