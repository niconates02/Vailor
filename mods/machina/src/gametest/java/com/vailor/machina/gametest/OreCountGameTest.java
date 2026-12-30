package com.vailor.machina.gametest;

import com.vailor.machina.MachinaMod;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Executor;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;

/** Counts ore in chunks of a real overworld, made next to the flat world of the tests. */
public final class OreCountGameTest {
	private static final int ACROSS = 9;

	@GameTest(maxTicks = 2000)
	public void oresAreAsCommonAsPlanned(GameTestHelper helper) throws Exception {
		MinecraftServer server = helper.getLevel().getServer();
		LevelStem stem = server.registryAccess().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).value()
				.createWorldDimensions().get(LevelStem.OVERWORLD).orElseThrow();
		ResourceKey<Level> name = ResourceKey.create(Registries.DIMENSION, MachinaMod.id("counted"));
		try (ServerLevel world = new ServerLevel(server, (Executor) field(server, "executor"), (LevelStorageSource.LevelStorageAccess) field(server, "storageSource"),
				new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()), name, stem, List.of(), false)) {
			Map<String, Double> plains = count(world, Biomes.PLAINS);
			Map<String, Double> hills = count(world, Biomes.WINDSWEPT_HILLS);
			Map<String, Double> cold = count(world, Biomes.SNOWY_TAIGA);
			Map<String, Double> ice = count(world, Biomes.ICE_CAVES);
			count(world, Biomes.SULFUR_CAVES);
			double tin = plains.getOrDefault("tin", 0D);
			double nickel = plains.getOrDefault("nickel", 0D);
			double silver = plains.getOrDefault("silver", 0D);
			helper.assertTrue(tin > plains.get("gold") && tin < plains.get("copper"), "tin " + plains);
			helper.assertTrue(nickel > 0 && nickel < plains.get("iron"), "nickel " + plains);
			helper.assertTrue(silver > 0 && silver < plains.get("iron"), "silver " + plains);
			helper.assertTrue(hills.get("tin") > tin * 1.2, "tin in the hills " + hills);
			helper.assertTrue(cold.get("silver") > silver * 1.2, "silver in the cold " + cold);
			for (String metal : List.of("tin", "nickel", "silver")) {
				helper.assertTrue(ice.getOrDefault(metal, 0D) > plains.get(metal) * 0.6, metal + " in the ice caves " + ice);
			}
		}
		helper.succeed();
	}

	private static Map<String, Double> count(ServerLevel world, ResourceKey<Biome> biome) {
		boolean cave = isCave(world, biome);
		ChunkPos middle = null;
		// A place where the biome goes all the way down, for the caves of ice and sulfur have ores of their own.
		for (int i = 0; i < 40 && middle == null; i++) {
			var found = world.findClosestBiome3d(b -> b.is(biome), new BlockPos((i % 7 - 3) * 1500, cave ? 0 : 80, (i / 7 - 3) * 1500), 3200, 64, 64);
			if (found != null && (cave || at(world, found.getFirst().atY(0)).is(biome) && at(world, found.getFirst().atY(-40)).is(biome))) {
				middle = ChunkPos.containing(found.getFirst());
			}
		}
		Map<String, Integer> all = new TreeMap<>();
		int counted = 0;
		for (int x = 0; x < ACROSS; x++) {
			for (int z = 0; z < ACROSS; z++) {
				LevelChunk chunk = world.getChunk(middle.x() + x - ACROSS / 2, middle.z() + z - ACROSS / 2);
				BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
				BlockPos inside = new BlockPos(chunk.getPos().getMiddleBlockX(), 0, chunk.getPos().getMiddleBlockZ());
				if (!at(world, inside).is(biome) || !cave && !at(world, inside.atY(80)).is(biome)) {
					continue;
				}
				counted++;
				for (int y = world.getMinY(); y <= world.getMaxY(); y++) {
					for (int i = 0; i < 256; i++) {
						var state = chunk.getBlockState(pos.set(chunk.getPos().getMinBlockX() + i % 16, y, chunk.getPos().getMinBlockZ() + i / 16));
						String ore = state.isAir() ? "" : BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
						if (ore.endsWith("_ore")) {
							all.merge(ore.replace("deepslate_", "").replace("_ore", ""), 1, Integer::sum);
						}
					}
				}
			}
		}
		Map<String, Double> average = new TreeMap<>();
		for (var one : all.entrySet()) {
			average.put(one.getKey(), one.getValue() / (double) counted);
		}
		MachinaMod.LOGGER.info("Ore a chunk in {} chunks of {}: {}", counted, biome.identifier(), average.entrySet().stream()
				.map(e -> String.format(Locale.ROOT, "%s %.1f", e.getKey(), e.getValue())).toList());
		return average;
	}

	private static boolean isCave(ServerLevel world, ResourceKey<Biome> biome) {
		return world.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome).is(BiomeTags.IS_CAVE);
	}

	/** Without making the chunk. */
	private static Holder<Biome> at(ServerLevel world, BlockPos pos) {
		return world.findClosestBiome3d(any -> true, pos, 1, 64, 64).getSecond();
	}

	private static Object field(MinecraftServer server, String name) throws ReflectiveOperationException {
		Field field = MinecraftServer.class.getDeclaredField(name);
		field.setAccessible(true);
		return field.get(server);
	}
}
