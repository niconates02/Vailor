package com.vailor.pack.gametest;

import com.vailor.pack.gametest.RealWorld.Walker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Not a test but a count: which land animals somebody meets who walks through these lands for five minutes. Run it with all mods and
 * once more {@code -Pwithout=wilds,encore,...} to see what the game alone has there: {@code -Ptests='census_game_test*'}.
 */
public final class CensusGameTest {
	static {
		RealWorld.beginsAnew();
	}

	private static final Logger LOG = LoggerFactory.getLogger("Census");
	private static final int WALK = 6000;
	private static final int HALF = 160;
	/** As far as somebody sees a bear on the ice. */
	private static final int SEES = 48;

	private record Walk(String land, BlockPos middle, Walker walker, Map<UUID, String> met) {
	}

	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = WALK + 200)
	public void whoLivesWhereTheGameHasFewAnimals(GameTestHelper helper) {
		if (!RealWorld.isAskedFor("census")) {
			helper.succeed();
			return;
		}
		ServerLevel level = RealWorld.of(helper);
		// The server starts with any weather, and rain keeps bees in their nests. Even so their number is mostly luck.
		level.getServer().setWeatherParameters(1_000_000, 0, false, false);
		LOG.info("CENSUS in clear weather");
		List<Walk> walks = new ArrayList<>();
		walks.addAll(walks(level, "frozen ocean", 6, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN));
		walks.addAll(walks(level, "meadow", 3, Biomes.MEADOW));
		// The first three are those of the first counts. Six, because so few animals live in one that luck decides.
		walks.addAll(walks(level, "mangrove swamp", 6, Biomes.MANGROVE_SWAMP));
		walks.addAll(walks(level, "swamp", 4, Biomes.SWAMP));
		helper.onEachTick(() -> walks.forEach(walk -> {
			walk.walker.walk(walk.middle, HALF, helper.getTick());
			if (helper.getTick() % 10 == 0) {
				level.getEntitiesOfClass(Mob.class, walk.walker.getBoundingBox().inflate(SEES), mob -> mob.getType().getCategory() == MobCategory.CREATURE)
						.forEach(mob -> walk.met.put(mob.getUUID(), EntityType.getKey(mob.getType()).toString()));
			}
		}));
		helper.runAfterDelay(WALK, () -> {
			Map<String, Map<String, Integer>> lands = new TreeMap<>();
			walks.forEach(walk -> {
				Map<String, Integer> kinds = new TreeMap<>();
				walk.met.values().forEach(kind -> kinds.merge(kind, 1, Integer::sum));
				LOG.info("CENSUS {} at {}: {}", walk.land, walk.middle.toShortString(), kinds);
				kinds.forEach((kind, count) -> lands.computeIfAbsent(walk.land, land -> new TreeMap<>()).merge(kind, count, Integer::sum));
				walk.walker.leave();
			});
			lands.forEach((land, kinds) -> LOG.info("CENSUS TOTAL {} ({} walks): {}", land, walks.stream().filter(walk -> walk.land.equals(land)).count(), kinds));
			helper.succeed();
		});
	}

	/**
	 * Who is rare is met on no walk at all, so this puts animals on the same land as new land gets them, many times over, and counts.
	 * It tells who can live there, and not how many frogs do: their number was four times higher in some runs than in others.
	 */
	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = 20_000)
	public void whomNewLandGets(GameTestHelper helper) {
		if (!RealWorld.isAskedFor("census_game_test_whom")) {
			helper.succeed();
			return;
		}
		ServerLevel level = RealWorld.of(helper);
		List<Walk> stands = new ArrayList<>();
		stands.addAll(walks(level, "mangrove swamp", 4, Biomes.MANGROVE_SWAMP));
		stands.addAll(walks(level, "swamp", 4, Biomes.SWAMP));
		// Nobody is found in land that is not awake yet.
		helper.startSequence().thenWaitUntil(() -> helper.assertTrue(stands.stream().allMatch(stand -> ChunkPos.rangeClosed(ChunkPos.containing(stand.middle), 4)
				.allMatch(chunk -> level.isPositionEntityTicking(chunk.getMiddleBlockPosition(0)))), "still asleep")).thenExecute(() -> {
			Map<String, Map<String, Integer>> lands = new TreeMap<>();
			for (Walk stand : stands) {
				Map<String, Integer> kinds = lands.computeIfAbsent(stand.land, land -> new TreeMap<>());
				ChunkPos.rangeClosed(ChunkPos.containing(stand.middle), 4).forEach(chunk -> putAndCount(level, chunk, kinds));
				stand.walker.leave();
			}
			lands.forEach((land, kinds) -> LOG.info("CENSUS NEW LAND {}: {}", land, kinds));
			helper.assertTrue(lands.values().stream().noneMatch(Map::isEmpty), "nobody at all");
		}).thenSucceed();
	}

	private static void putAndCount(ServerLevel level, ChunkPos chunk, Map<String, Integer> kinds) {
		AABB column = new AABB(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX() + 1, level.getMaxY(), chunk.getMaxBlockZ() + 1);
		level.getEntitiesOfClass(Mob.class, column).forEach(Mob::discard);
		for (int i = 0; i < 60; i++) {
			NaturalSpawner.spawnMobsForChunkGeneration(level, chunk.getMiddleBlockPosition(level.getSeaLevel()), chunk, level.getRandom());
			for (Mob mob : level.getEntitiesOfClass(Mob.class, column)) {
				kinds.merge(EntityType.getKey(mob.getType()).toString(), 1, Integer::sum);
				mob.discard();
			}
		}
	}

	@SafeVarargs
	private static List<Walk> walks(ServerLevel level, String land, int wanted, ResourceKey<Biome>... biomes) {
		List<Walk> walks = new ArrayList<>();
		for (BlockPos middle : RealWorld.stretches(level, biome -> List.of(biomes).stream().anyMatch(biome::is), HALF, wanted)) {
			walks.add(new Walk(land, middle, Walker.join(level, middle, "walker" + UUID.randomUUID().toString().substring(0, 6)), new HashMap<>()));
		}
		LOG.info("CENSUS {}: {} of {} places found", land, walks.size(), wanted);
		return walks;
	}
}
