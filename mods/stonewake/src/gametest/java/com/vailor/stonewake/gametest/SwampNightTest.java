package com.vailor.stonewake.gametest;

import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.swamp.SwampGolem;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Not a test but a count: how many swamp golems somebody meets who walks through a swamp for a whole night. It takes many minutes, so
 * it runs only when asked for: {@code -Ptests='swamp_night_test_walk*'}. The mod's rarity comes from here.
 */
public final class SwampNightTest {
	private static final Logger LOG = LoggerFactory.getLogger("SwampNight");
	private static final int SETTLING = 200;
	/** From dusk to dawn. */
	private static final int NIGHT = 10_000;
	private static final int PLACES = 8;
	private static final int HALF = 128;
	private static final double A_STEP = 0.215;
	/** Near enough to see its eyes. */
	private static final double MEETS = 16;

	private record Walk(ResourceKey<Biome> land, BlockPos middle, TestPlayer walker, Set<UUID> met) {
	}

	@GameTest(environment = "vailor_stonewake_test:swamp_night", maxTicks = SETTLING + NIGHT + 100)
	public void walk(GameTestHelper helper) {
		if (!System.getProperty("fabric-api.gametest.filter", "").contains("swamp_night_test")) {
			helper.succeed();
			return;
		}
		var server = helper.getLevel().getServer();
		server.getPlayerList().setViewDistance(5);
		server.getPlayerList().setSimulationDistance(5);
		ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("vailor_stonewake_test", "real")));
		List<Walk> walks = new ArrayList<>();
		for (ResourceKey<Biome> land : List.of(Biomes.SWAMP, Biomes.MANGROVE_SWAMP)) {
			for (BlockPos middle : stretches(level, land)) {
				TestPlayer walker = TestPlayer.join(helper, 0, 1, 0);
				walker.teleportTo(level, middle.getX() + 0.5, 100, middle.getZ() + 0.5, Set.of(), 0, 0, true);
				walker.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
				walks.add(new Walk(land, middle, walker, new HashSet<>()));
			}
		}
		int[] came = {0, 0};
		ServerEntityEvents.ENTITY_LOAD.register((entity, in) -> {
			if (in == level) {
				came[0] += entity instanceof SwampGolem ? 1 : 0;
				came[1] += entity.getType() == EntityTypes.ZOMBIE ? 1 : 0;
			}
		});
		helper.onEachTick(() -> walks.forEach(walk -> {
			step(level, walk, helper.getTick());
			for (SwampGolem golem : level.getEntitiesOfClass(SwampGolem.class, walk.walker.getBoundingBox().inflate(MEETS))) {
				// Met is met: somebody deals with it, and the swamp is free for the next.
				walk.met.add(golem.getUUID());
				golem.discard();
			}
		}));
		helper.runAfterDelay(SETTLING + NIGHT, () -> {
			LOG.info("SWAMP NIGHT {} golems and {} zombies came up around {} walkers", came[0], came[1], walks.size());
			for (ResourceKey<Biome> land : List.of(Biomes.SWAMP, Biomes.MANGROVE_SWAMP)) {
				List<Integer> met = walks.stream().filter(walk -> walk.land == land).map(walk -> walk.met.size()).toList();
				LOG.info("SWAMP NIGHT {}: met {}, on average {}", land.identifier().getPath(), met, met.stream().mapToInt(Integer::intValue).average().orElse(-1));
			}
			walks.forEach(walk -> walk.walker.leave());
			helper.succeed();
		});
	}

	/** To and fro, over whatever is in the way. */
	private static void step(ServerLevel level, Walk walk, long tick) {
		TestPlayer player = walk.walker;
		player.setHealth(player.getMaxHealth());
		double along = (tick * A_STEP + HALF) % (4.0 * HALF);
		double x = walk.middle.getX() + (along < 2 * HALF ? along - HALF : 3.0 * HALF - along);
		BlockPos to = BlockPos.containing(x, 0, walk.middle.getZ());
		if (level.hasChunkAt(to)) {
			player.setPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, to.getX(), to.getZ()), walk.middle.getZ() + 0.5);
			level.getChunkSource().move(player);
		}
	}

	/** Middles of stretches from west to east, a thousand blocks from each other. */
	private static List<BlockPos> stretches(ServerLevel level, ResourceKey<Biome> land) {
		var biomes = level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
		List<BlockPos> found = new ArrayList<>();
		for (int x = -16000; x < 16000 && found.size() < PLACES; x += 64) {
			for (int z = -16000; z < 16000 && found.size() < PLACES; z += 64) {
				BlockPos pos = new BlockPos(x, level.getSeaLevel(), z);
				boolean all = found.stream().allMatch(other -> other.distManhattan(pos) > 1000);
				for (int along = -HALF; along <= HALF && all; along += 32) {
					all = biomes.getNoiseBiome(QuartPos.fromBlock(x + along), QuartPos.fromBlock(70), QuartPos.fromBlock(z)).is(land);
				}
				if (all) {
					found.add(pos);
				}
			}
		}
		return found;
	}
}
