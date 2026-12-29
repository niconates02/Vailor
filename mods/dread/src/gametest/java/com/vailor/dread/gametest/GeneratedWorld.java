package com.vailor.dread.gametest;

import com.vailor.dread.DreadMod;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.Executor;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;

/**
 * An overworld as a player gets it, with structures, beside the flat one of the tests, which has none. The
 * server offers no way to add a world or to switch structures on, so this reaches for its private fields.
 * Use it within one tick, and close it: while it is open every world of the server makes structures.
 */
final class GeneratedWorld implements AutoCloseable {
	private final WorldOptions options;
	private final ServerLevel level;

	GeneratedWorld(MinecraftServer server) {
		RegistryAccess registries = server.registryAccess();
		Holder<NoiseGeneratorSettings> settings = registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
		MultiNoiseBiomeSource biomes = MultiNoiseBiomeSource.createFromPreset(registries
				.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
		LevelStem stem = new LevelStem(registries.lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(BuiltinDimensionTypes.OVERWORLD),
				new NoiseBasedChunkGenerator(biomes, settings));
		options = server.getWorldGenSettings().options();
		makeStructures(true);
		level = new ServerLevel(server, (Executor) read(server, "executor"), (LevelStorageSource.LevelStorageAccess) read(server, "storageSource"),
				new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()),
				ResourceKey.create(Registries.DIMENSION, DreadMod.id("generated_" + System.nanoTime())), stem, List.of(), false);
	}

	ServerLevel level() {
		return level;
	}

	@Override
	public void close() throws IOException {
		makeStructures(false);
		level.close();
	}

	private void makeStructures(boolean on) {
		try {
			Field field = WorldOptions.class.getDeclaredField("generateStructures");
			field.setAccessible(true);
			field.setBoolean(options, on);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Object read(MinecraftServer server, String name) {
		try {
			Field field = MinecraftServer.class.getDeclaredField(name);
			field.setAccessible(true);
			return field.get(server);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
