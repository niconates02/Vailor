package com.vailor.wilds.gametest.animals;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.river.RiverSpawning;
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
import net.minecraft.tags.TagKey;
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
 * Not a test but a count: generates a few places of a real world, lets five minutes pass around a
 * player in each, and prints who lives there. It takes minutes, so it only runs when asked for by
 * name: {@code ./gradlew :wilds:runGameTest --rerun -Ptests='census_test_rivers*'}. With
 * {@code census_test_dry*} players walk through deserts instead, five minutes by day and five by night.
 */
public class CensusTest {
	private static final Logger LOG = LoggerFactory.getLogger("Census");
	private static final int WATCHED_FOR = 6000;
	private static final int VIEW = 9;
	/** Blocks from the player that count: one stretch of river. */
	private static final int AROUND = 48;

	/** Blocks a player walks in a tick, and how far from the middle before turning round. */
	private static final double WALKS = 0.215;
	private static final int WALKS_FAR = 128;
	/** Near enough to notice something small. */
	private static final int NOTICES = 16;

	private record Place(String climate, BlockPos pos) {
	}

	private static boolean isAskedFor() {
		return System.getProperty("fabric-api.gametest.filter", "").contains("census");
	}

	@GameTest(maxTicks = WATCHED_FOR + 200)
	public void riversOfTheRealWorld(GameTestHelper helper) {
		if (!isAskedFor()) {
			helper.succeed();
			return;
		}
		ServerLevel real = real(helper);
		List<Place> places = new ArrayList<>();
		for (String climate : List.of("hippo", "piranha", "otter")) {
			places.addAll(rivers(real, climate, RiverSpawning.land(climate), 2));
		}
		places.addAll(biome(real, "swamp", AnimalType.biomes("snapping_turtle"), 1));
		places.addAll(biome(real, "desert", AnimalType.biomes("roadrunner"), 2));
		places.addAll(biome(real, "forest", AnimalType.biomes("snail"), 1));
		List<TestPlayer> players = new ArrayList<>();
		for (Place place : places) {
			players.add(visit(helper, real, place.pos));
		}
		for (int minute = 0; minute <= 5; minute++) {
			int now = minute;
			helper.runAfterDelay(Math.max(20, minute * 1200L), () -> count(real, places, players, now));
		}
		helper.runAfterDelay(WATCHED_FOR + 40, () -> {
			players.forEach(TestPlayer::leave);
			helper.succeed();
		});
	}

	/** Who lives along the coasts and in the open sea. Ask for {@code census_test_seas*}. */
	@GameTest(maxTicks = WATCHED_FOR + 200, environment = Animals.DAY)
	public void seasAndShores(GameTestHelper helper) {
		if (!isAskedFor()) {
			helper.succeed();
			return;
		}
		ServerLevel real = real(helper);
		List<Place> places = new ArrayList<>();
		for (var key : List.of(Biomes.BEACH, Biomes.STONY_SHORE, Biomes.OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_OCEAN, Biomes.LUKEWARM_OCEAN)) {
			places.addAll(places(real, key.identifier().getPath(), biome -> biome.is(key), 2));
		}
		List<TestPlayer> players = places.stream().map(place -> visit(helper, real, place.pos)).toList();
		for (int minute : new int[] {1, 3, 5}) {
			helper.runAfterDelay(minute * 1200L, () -> count(real, places, players, minute));
		}
		helper.runAfterDelay(WATCHED_FOR + 40, () -> {
			players.forEach(TestPlayer::leave);
			helper.succeed();
		});
	}

	private static List<Place> places(ServerLevel level, String name, Predicate<Holder<Biome>> wantedLand, int wanted) {
		NoiseBiomeResolver biomes = resolver(level);
		List<Place> found = new ArrayList<>();
		for (int x = -6000; x < 6000 && found.size() < wanted; x += 48) {
			for (int z = -6000; z < 6000 && found.size() < wanted; z += 48) {
				BlockPos pos = new BlockPos(x, level.getSeaLevel(), z);
				if (far(found, pos) && wantedLand.test(biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(63), QuartPos.fromBlock(z)))
						&& wantedLand.test(biomes.getNoiseBiome(QuartPos.fromBlock(x + 8), QuartPos.fromBlock(63), QuartPos.fromBlock(z)))) {
					found.add(new Place(name, pos));
				}
			}
		}
		return found;
	}

	private static ServerLevel real(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		server.getPlayerList().setViewDistance(VIEW);
		server.getPlayerList().setSimulationDistance(VIEW);
		return server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("vailor_wilds_test", "real")));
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

	@GameTest(maxTicks = WATCHED_FOR + 200, environment = Animals.DAY)
	public void dryLandAndColdRiversByDay(GameTestHelper helper) {
		cross(helper, "day");
	}

	@GameTest(maxTicks = WATCHED_FOR + 200, environment = Animals.NIGHT)
	public void dryLandAndColdRiversByNight(GameTestHelper helper) {
		cross(helper, "night");
	}

	/** Who a player meets on foot in dry country, and who lives in cold rivers. */
	private static void cross(GameTestHelper helper, String when) {
		if (!isAskedFor()) {
			helper.succeed();
			return;
		}
		ServerLevel real = real(helper);
		List<Place> walks = new ArrayList<>(wide(real, "desert", biome -> biome.is(Biomes.DESERT), 6));
		walks.addAll(wide(real, "badlands", biome -> biome.is(BiomeTags.IS_BADLANDS), 3));
		List<Place> rivers = frozenRivers(real, 4);
		List<TestPlayer> walkers = walks.stream().map(place -> visit(helper, real, place.pos)).toList();
		List<TestPlayer> watchers = rivers.stream().map(place -> visit(helper, real, place.pos)).toList();
		List<Map<UUID, String>> met = walks.stream().map(place -> (Map<UUID, String>) new HashMap<UUID, String>()).toList();
		helper.onEachTick(() -> {
			for (int i = 0; i < walks.size(); i++) {
				walk(real, walks.get(i).pos, walkers.get(i), helper.getTick());
				if (helper.getTick() % 10 == 0) {
					for (WildAnimal animal : real.getEntitiesOfClass(WildAnimal.class, walkers.get(i).getBoundingBox().inflate(NOTICES))) {
						met.get(i).put(animal.getUUID(), EntityType.getKey(animal.getType()).getPath());
					}
				}
			}
		});
		for (int minute : new int[] {1, 3, 5}) {
			helper.runAfterDelay(minute * 1200L, () -> count(real, rivers, watchers, minute));
		}
		helper.runAfterDelay(WATCHED_FOR + 40, () -> {
			for (int i = 0; i < walks.size(); i++) {
				Map<String, Integer> kinds = new TreeMap<>();
				met.get(i).values().forEach(name -> kinds.merge(name, 1, Integer::sum));
				Map<String, Integer> ambient = new TreeMap<>();
				real.getEntitiesOfClass(Mob.class, walkers.get(i).getBoundingBox().inflate(128),
						mob -> mob.getType().getCategory() == MobCategory.AMBIENT)
						.forEach(mob -> ambient.merge(EntityType.getKey(mob.getType()).getPath(), 1, Integer::sum));
				LOG.info("CROSSING by {} (dark {}) {} {}: met {} | ambient within 128 at the end {}", when, real.isDarkOutside(),
						walks.get(i).climate, walks.get(i).pos.toShortString(), kinds, ambient);
			}
			walkers.forEach(TestPlayer::leave);
			watchers.forEach(TestPlayer::leave);
			helper.succeed();
		});
	}

	/** To and fro along a line, over whatever is in the way. */
	private static void walk(ServerLevel level, BlockPos middle, TestPlayer player, long tick) {
		double along = (tick * WALKS + WALKS_FAR) % (4 * WALKS_FAR);
		double x = middle.getX() + (along < 2 * WALKS_FAR ? along - WALKS_FAR : 3 * WALKS_FAR - along);
		double z = middle.getZ() + 0.5;
		if (level.hasChunkAt(BlockPos.containing(x, 0, z))) {
			player.setPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), middle.getZ()), z);
			level.getChunkSource().move(player);
		}
	}

	/** Places with nothing else along the whole walk. */
	private static List<Place> wide(ServerLevel level, String name, Predicate<Holder<Biome>> wantedLand, int wanted) {
		NoiseBiomeResolver biomes = resolver(level);
		List<Place> found = new ArrayList<>();
		for (int x = -9000; x < 9000 && found.size() < wanted; x += 64) {
			for (int z = -9000; z < 9000 && found.size() < wanted; z += 64) {
				boolean all = true;
				for (int along = -WALKS_FAR; along <= WALKS_FAR && all; along += 32) {
					all = wantedLand.test(biomes.getNoiseBiome(QuartPos.fromBlock(x + along), QuartPos.fromBlock(70), QuartPos.fromBlock(z)));
				}
				BlockPos pos = new BlockPos(x, level.getSeaLevel(), z);
				if (all && far(found, pos)) {
					found.add(new Place(name, pos));
				}
			}
		}
		return found;
	}

	private static List<Place> frozenRivers(ServerLevel level, int wanted) {
		NoiseBiomeResolver biomes = resolver(level);
		List<Place> found = new ArrayList<>();
		for (int x = -6000; x < 6000 && found.size() < wanted; x += 48) {
			for (int z = -6000; z < 6000 && found.size() < wanted; z += 48) {
				BlockPos pos = new BlockPos(x, level.getSeaLevel(), z);
				if (biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(63), QuartPos.fromBlock(z)).is(Biomes.FROZEN_RIVER)
						&& isRiver(biomes, x + 8, z) && isRiver(biomes, x, z + 8) && far(found, pos)) {
					found.add(new Place("frozen river", pos));
				}
			}
		}
		return found;
	}

	private static void count(ServerLevel level, List<Place> places, List<TestPlayer> players, int minute) {
		for (int i = 0; i < places.size(); i++) {
			var here = players.get(i).position();
			Map<String, Integer> river = new TreeMap<>();
			Map<String, Integer> others = new TreeMap<>();
			Map<String, Integer> wide = new TreeMap<>();
			for (Mob mob : level.getEntitiesOfClass(Mob.class, players.get(i).getBoundingBox().inflate(128))) {
				if (mob.getType().getCategory() == MobCategory.MONSTER) {
					continue;
				}
				String name = EntityType.getKey(mob.getType()).getPath();
				boolean near = Math.abs(mob.getX() - here.x) <= AROUND && Math.abs(mob.getZ() - here.z) <= AROUND;
				if (mob.is(RiverSpawning.RIVER_ANIMALS)) {
					(near ? river : wide).merge(name, 1, Integer::sum);
				} else if (near) {
					others.merge(name, 1, Integer::sum);
				}
			}
			LOG.info("CENSUS minute {} {} {}: river {} | river animals 48-128 blocks away {} | others near {}", minute,
					places.get(i).climate, places.get(i).pos.toShortString(), river, wide, others);
		}
	}

	/** Rivers wide enough to matter, at least 400 blocks from each other. */
	private static List<Place> rivers(ServerLevel level, String name, TagKey<Biome> land, int wanted) {
		NoiseBiomeResolver biomes = resolver(level);
		List<Place> found = new ArrayList<>();
		for (int x = -6000; x < 6000 && found.size() < wanted; x += 48) {
			for (int z = -6000; z < 6000 && found.size() < wanted; z += 48) {
				if (isRiver(biomes, x, z) && isRiver(biomes, x + 8, z) && isRiver(biomes, x, z + 8)) {
					BlockPos pos = new BlockPos(x, level.getSeaLevel(), z);
					if (RiverSpawning.isNear(level, pos, land) && far(found, pos)) {
						found.add(new Place("river of " + name, pos));
					}
				}
			}
		}
		return found;
	}

	private static List<Place> biome(ServerLevel level, String name, TagKey<Biome> tag, int wanted) {
		NoiseBiomeResolver biomes = resolver(level);
		List<Place> found = new ArrayList<>();
		for (int x = -6000; x < 6000 && found.size() < wanted; x += 48) {
			for (int z = -6000; z < 6000 && found.size() < wanted; z += 48) {
				BlockPos pos = new BlockPos(x, level.getSeaLevel(), z);
				boolean all = !isRiver(biomes, x, z);
				for (int side = 0; side < 9 && all; side++) {
					all = biomes.getNoiseBiome(QuartPos.fromBlock(x + (side % 3 - 1) * 32), QuartPos.fromBlock(63),
							QuartPos.fromBlock(z + (side / 3 - 1) * 32)).is(tag);
				}
				if (all && far(found, pos)) {
					found.add(new Place(name, pos));
				}
			}
		}
		return found;
	}

	private static boolean far(List<Place> found, BlockPos pos) {
		return found.stream().allMatch(other -> other.pos.distManhattan(pos) > 800);
	}

	private static boolean isRiver(NoiseBiomeResolver biomes, int x, int z) {
		return biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(63), QuartPos.fromBlock(z)).is(BiomeTags.IS_RIVER);
	}

	private static NoiseBiomeResolver resolver(ServerLevel level) {
		return level.getChunkSource().getGenerator().getBiomeSource()
				.createUncachedResolver(level.getChunkSource().randomState());
	}
}
