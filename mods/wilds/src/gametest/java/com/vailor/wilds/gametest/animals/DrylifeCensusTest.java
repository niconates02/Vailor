package com.vailor.wilds.gametest.animals;

import com.vailor.wilds.infrastructure.drylife.DrylifeAnimals;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Not a test but a count of coyotes, jackals and bighorns: players walk for five minutes through eight deserts and eight
 * badlands of a real world, by day and by night. Only when asked for: {@code -Ptests='drylife_census_test_*'}. Read the
 * lines that contain DRYLIFE.
 */
public final class DrylifeCensusTest {
	private static final Logger LOG = LoggerFactory.getLogger("Census");
	private static final int WALKED_FOR = 6000;
	private static final int VIEW = 8;
	private static final int PLACES = 8;
	private static final double WALKS = 0.215;
	private static final int WALKS_FAR = 128;
	private static final int[] SEEN_WITHIN = {16, 48};
	private static final List<EntityType<? extends WildAnimal>> OURS = List.of(DrylifeAnimals.COYOTE, DrylifeAnimals.JACKAL, DrylifeAnimals.BIGHORN);

	private record Walk(String land, BlockPos middle, TestPlayer player, List<Map<UUID, String>> met) {
	}

	@GameTest(maxTicks = WALKED_FOR + 200, environment = Animals.DAY)
	public void byDay(GameTestHelper helper) {
		count(helper, "day");
	}

	@GameTest(maxTicks = WALKED_FOR + 200, environment = Animals.NIGHT)
	public void byNight(GameTestHelper helper) {
		count(helper, "night");
	}

	private static void count(GameTestHelper helper, String when) {
		if (!System.getProperty("fabric-api.gametest.filter", "").contains("census")) {
			helper.succeed();
			return;
		}
		var server = helper.getLevel().getServer();
		server.getPlayerList().setViewDistance(VIEW);
		server.getPlayerList().setSimulationDistance(VIEW);
		ServerLevel real = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("vailor_wilds_test", "real")));
		List<Walk> walks = new ArrayList<>();
		// By night elsewhere, so that nobody is counted twice.
		int from = when.equals("day") ? -61000 : 1000;
		walks(helper, real, walks, "desert", biome -> biome.is(Biomes.DESERT), from);
		walks(helper, real, walks, "badlands", biome -> biome.is(BiomeTags.IS_BADLANDS), from);
		helper.onEachTick(() -> {
			for (Walk walk : walks) {
				step(real, walk, helper.getTick());
				if (helper.getTick() % 10 == 0) {
					for (int i = 0; i < SEEN_WITHIN.length; i++) {
						for (Mob mob : real.getEntitiesOfClass(Mob.class, walk.player.getBoundingBox().inflate(SEEN_WITHIN[i]),
								mob -> mob.getType().getCategory() == MobCategory.CREATURE)) {
							walk.met.get(i).put(mob.getUUID(), name(mob));
						}
					}
				}
			}
		});
		helper.runAfterDelay(WALKED_FOR + 40, () -> {
			for (Walk walk : walks) {
				LOG.info("DRYLIFE {} {} {}: within 16 blocks {} | within 48 {}", when, walk.land, walk.middle.toShortString(), sum(walk.met.get(0)), sum(walk.met.get(1)));
			}
			for (String land : List.of("desert", "badlands")) {
				List<Walk> there = walks.stream().filter(walk -> walk.land.equals(land)).toList();
				for (EntityType<?> type : OURS) {
					String name = EntityType.getKey(type).getPath();
					LOG.info("DRYLIFE SUM {} {}: {} met on {} walks within 16, on {} within 48, of {}; {} animals", when, land, name, walksWith(there, 0, name),
							walksWith(there, 1, name), there.size(), there.stream().flatMap(walk -> walk.met.get(1).values().stream()).filter(name::equals).count());
				}
			}
			walks.forEach(walk -> walk.player.leave());
			helper.succeed();
		});
	}

	private static long walksWith(List<Walk> walks, int range, String name) {
		return walks.stream().filter(walk -> walk.met.get(range).containsValue(name)).count();
	}

	private static String name(Mob mob) {
		return EntityType.getKey(mob.getType()).getPath();
	}

	private static Map<String, Integer> sum(Map<UUID, String> met) {
		Map<String, Integer> kinds = new TreeMap<>();
		met.values().forEach(name -> kinds.merge(name, 1, Integer::sum));
		return kinds;
	}

	private static void step(ServerLevel level, Walk walk, long tick) {
		double along = (tick * WALKS + WALKS_FAR) % (4 * WALKS_FAR);
		double x = walk.middle.getX() + (along < 2 * WALKS_FAR ? along - WALKS_FAR : 3 * WALKS_FAR - along);
		double z = walk.middle.getZ() + 0.5;
		if (level.hasChunkAt(BlockPos.containing(x, 0, z))) {
			walk.player.setPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), walk.middle.getZ()), z);
			level.getChunkSource().move(walk.player);
		}
	}

	private static void walks(GameTestHelper helper, ServerLevel level, List<Walk> walks, String land, Predicate<Holder<Biome>> wanted, int from) {
		NoiseBiomeResolver biomes = level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
		int found = 0;
		for (int x = from; x < from + 60000 && found < PLACES; x += 128) {
			for (int z = -30000; z < 30000 && found < PLACES; z += 128) {
				BlockPos pos = new BlockPos(x, level.getSeaLevel(), z);
				boolean all = walks.stream().allMatch(walk -> walk.middle.distManhattan(pos) > 800);
				for (int along = -WALKS_FAR; along <= WALKS_FAR && all; along += 32) {
					all = wanted.test(biomes.getNoiseBiome(QuartPos.fromBlock(x + along), QuartPos.fromBlock(70), QuartPos.fromBlock(z)));
				}
				if (all) {
					found++;
					walks.add(new Walk(land, pos, visit(helper, level, pos), List.of(new HashMap<>(), new HashMap<>())));
				}
			}
		}
	}

	private static TestPlayer visit(GameTestHelper helper, ServerLevel real, BlockPos pos) {
		TestPlayer player = TestPlayer.join(helper, 1, 1, 1);
		player.getAbilities().invulnerable = true;
		real.getChunk(pos);
		int y = real.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
		player.teleportTo(real, pos.getX() + 0.5, y, pos.getZ() + 0.5, Set.of(), 0, 0, true);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setNoGravity(true);
		return player;
	}
}
