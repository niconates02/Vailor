package com.vailor.core.game;

import com.vailor.core.published.WorldPosition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Converts between the game's places and the game-free ones used in published events. */
public final class Positions {
	private Positions() {
	}

	public static WorldPosition of(Level level, Vec3 point) {
		return new WorldPosition(level.dimension().identifier().toString(), point.x, point.y, point.z);
	}

	public static WorldPosition of(Level level, BlockPos block) {
		return of(level, Vec3.atCenterOf(block));
	}

	public static WorldPosition of(Entity entity) {
		return of(entity.level(), entity.position());
	}

	public static Vec3 point(WorldPosition position) {
		return new Vec3(position.x(), position.y(), position.z());
	}

	/** What a world is called in the middle of a sentence. One the mods do not know goes by its id. */
	public static Component name(Level level) {
		String id = level.dimension().identifier().toString();
		return Component.translatableWithFallback("vailor_core.world." + id.replace(':', '.'), id);
	}

	/** The dimension a position is in, or null if this server does not have it. */
	public static @Nullable ServerLevel level(MinecraftServer server, WorldPosition position) {
		return server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(position.dimension())));
	}
}
