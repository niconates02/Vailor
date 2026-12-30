package com.vailor.refrain.infrastructure;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.allay.Allay;

/** The allays that are in the world now, of any color, so that nobody has to search all creatures for them. */
public final class Loaded {
	private static final Map<ServerLevel, Set<Allay>> ALLAYS = new HashMap<>();

	private Loaded() {
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Allay allay) {
				ALLAYS.computeIfAbsent(level, there -> new LinkedHashSet<>()).add(allay);
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof Allay allay && ALLAYS.containsKey(level)) {
				ALLAYS.get(level).remove(allay);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ALLAYS.clear());
	}

	/** A copy: who looks through it may send some of them away. */
	public static List<Allay> in(ServerLevel level) {
		Set<Allay> allays = ALLAYS.get(level);
		return allays == null || allays.isEmpty() ? List.of() : List.copyOf(allays);
	}
}
