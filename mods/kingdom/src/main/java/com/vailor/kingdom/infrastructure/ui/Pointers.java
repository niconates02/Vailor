package com.vailor.kingdom.infrastructure.ui;

import com.vailor.kingdom.domain.Spot;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Sparks that show one player where something is missing, for as long as it takes to look around. */
public final class Pointers {
	private static final int LASTS = 200;
	private static final int EVERY = 8;

	private record Pointer(UUID player, List<Spot> spots, int until) {
	}

	private static final List<Pointer> POINTERS = new ArrayList<>();

	private Pointers() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Pointers::tick);
	}

	static void show(ServerPlayer player, List<Spot> spots) {
		if (!spots.isEmpty()) {
			POINTERS.add(new Pointer(player.getUUID(), List.copyOf(spots), player.level().getServer().getTickCount() + LASTS));
		}
	}

	private static void tick(MinecraftServer server) {
		if (POINTERS.isEmpty() || server.getTickCount() % EVERY != 0) {
			return;
		}
		POINTERS.removeIf(pointer -> pointer.until < server.getTickCount() || pointer.until > server.getTickCount() + LASTS);
		for (Pointer pointer : POINTERS) {
			ServerPlayer player = server.getPlayerList().getPlayer(pointer.player);
			if (player != null) {
				pointer.spots.forEach(spot -> player.level().sendParticles(player, ParticleTypes.END_ROD, true, true,
						spot.x() + 0.5, spot.y() + 0.5, spot.z() + 0.5, 1, 0.15, 0.15, 0.15, 0.005));
			}
		}
	}
}
