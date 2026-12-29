package com.vailor.kingdom.infrastructure;

import com.vailor.kingdom.domain.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/** Converts between the game's places and the game-free ones, and asks about places without loading them. */
public final class Spots {
	private Spots() {
	}

	public static Spot of(BlockPos pos) {
		return new Spot(pos.getX(), pos.getY(), pos.getZ());
	}

	public static BlockPos pos(Spot spot) {
		return new BlockPos(spot.x(), spot.y(), spot.z());
	}

	public static String dimension(Level level) {
		return level.dimension().identifier().toString();
	}

	public static @Nullable ServerLevel level(MinecraftServer server, String dimension) {
		Identifier id = Identifier.tryParse(dimension);
		return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
	}

	public static @Nullable LevelChunk loadedChunk(ServerLevel level, BlockPos pos) {
		return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
	}

	public static boolean isLoaded(ServerLevel level, BlockPos pos) {
		return loadedChunk(level, pos) != null;
	}
}
