package com.vailor.wilds.gametest.animals;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Not tests but measurements of all the animals together: what they cost, what can spawn where, and
 * who lives in a real landscape. They take minutes, so they only run when asked for by name:
 * {@code ./gradlew :wilds:runGameTest --rerun -Ptests='survey_test_cost*'}, and the same with
 * {@code survey_test_spawns*}, {@code survey_test_life*}, {@code survey_test_lives_in_open*} and
 * {@code survey_test_lives_in_woods*}. Not two at once: they would slow each
 * other down. Read the lines that contain SURVEY.
 *
 * <p>The landscape is saved between runs, with the animals it was made with. To count after a change
 * of the spawn weights, first remove {@code build/run/gameTest/world/dimensions/vailor_wilds_test/real},
 * or the old animals are counted again.
 */
public class SurveyTest {
	private static final Logger LOG = LoggerFactory.getLogger("Survey");
	private static final int CROWD = 60;
	private static final int ENDS = 4600;
	/** Seen in groups, so they come in groups here too. */
	private static final List<String> HERDS = List.of("zebra", "gazelle", "warthog", "deer", "lion", "hyena", "capybara", "duck", "piranha", "monkey", "elephant");
	private static final List<EntityType<?>> VANILLA = List.of(EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.PIG, EntityTypes.CHICKEN,
			EntityTypes.WOLF, EntityTypes.FOX, EntityTypes.RABBIT, EntityTypes.HORSE, EntityTypes.GOAT, EntityTypes.PARROT,
			EntityTypes.DOLPHIN, EntityTypes.SQUID, EntityTypes.COD, EntityTypes.TURTLE, EntityTypes.POLAR_BEAR);

	private static boolean isAskedFor() {
		return System.getProperty("fabric-api.gametest.filter", "").contains("survey");
	}

	// ---- Cost ----

	@GameTest(maxTicks = ENDS + 100, environment = Animals.DAY)
	public void costByDay(GameTestHelper helper) {
		cost(helper, "day");
	}

	@GameTest(maxTicks = ENDS + 100, environment = Animals.NIGHT)
	public void costByNight(GameTestHelper helper) {
		cost(helper, "night");
	}

	private static void cost(GameTestHelper helper, String when) {
		if (!isAskedFor()) {
			helper.succeed();
			return;
		}
		ServerLevel level = real(helper);
		var server = level.getServer();
		server.getPlayerList().setViewDistance(8);
		server.getPlayerList().setSimulationDistance(8);
		BlockPos spot = coast(level);
		TestPlayer player = visit(helper, level, spot);
		level.getGameRules().set(GameRules.SPAWN_MOBS, false, server);
		Stopwatch watch = new Stopwatch(level);
		List<Mob> crowd = new ArrayList<>();
		helper.runAfterDelay(200, () -> watch.start(when + ", nobody added"));
		helper.runAfterDelay(1000, () -> {
			watch.report(0);
			for (int i = 0; i < CROWD; i++) {
				crowd.add(add(level, spot, VANILLA.get(i % VANILLA.size()), i));
			}
		});
		helper.runAfterDelay(1400, () -> watch.start(when + ", 60 vanilla animals"));
		helper.runAfterDelay(2200, () -> {
			watch.report(crowd.stream().filter(Entity::isAlive).count());
			crowd.forEach(Entity::discard);
			crowd.clear();
			List<EntityType<?>> kinds = new ArrayList<>(ours());
			for (int i = 0; kinds.size() < CROWD; i++) {
				String herd = HERDS.get(i % HERDS.size());
				kinds.add(ours().stream().filter(type -> name(type).equals(herd)).findFirst().orElseThrow());
			}
			for (int i = 0; i < kinds.size(); i++) {
				Mob mob = add(level, spot, kinds.get(i), i);
				watch.time(mob);
				crowd.add(mob);
			}
			LOG.info("SURVEY {} at {}: {} kinds, {} animals", when, spot.toShortString(), ours().size(), crowd.size());
		});
		helper.runAfterDelay(3000, () -> watch.start(when + ", 60 of ours"));
		helper.runAfterDelay(ENDS, () -> {
			watch.report(crowd.stream().filter(Entity::isAlive).count());
			watch.stop();
			crowd.forEach(Entity::discard);
			level.getGameRules().set(GameRules.SPAWN_MOBS, true, server);
			player.leave();
			helper.succeed();
		});
	}

	private static Mob add(ServerLevel level, BlockPos spot, EntityType<?> type, int seed) {
		Random random = new Random(seed * 31L + 7);
		boolean swims = type.getCategory() == MobCategory.WATER_CREATURE || type.getCategory() == MobCategory.WATER_AMBIENT;
		BlockPos at = spot;
		for (int i = 0; i < 400; i++) {
			int x = spot.getX() + random.nextInt(81) - 40;
			int z = spot.getZ() + random.nextInt(81) - 40;
			level.getChunk(x >> 4, z >> 4);
			int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
			if (swims ? top - floor >= 4 : top == floor) {
				at = new BlockPos(x, swims ? top - 3 : top, z);
				break;
			}
		}
		Mob mob = (Mob) type.create(level, EntitySpawnReason.COMMAND);
		mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextInt(360), 0);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.COMMAND, null);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		return mob;
	}

	/** Dry land with the sea in reach, so that every kind finds a place. */
	private static BlockPos coast(ServerLevel level) {
		NoiseBiomeResolver biomes = resolver(level);
		for (int x = -4000; x < 4000; x += 32) {
			for (int z = -4000; z < 4000; z += 32) {
				int sea = 0;
				int land = 0;
				for (int side = 0; side < 49; side++) {
					var biome = at(biomes, x + (side % 7 - 3) * 13, z + (side / 7 - 3) * 13);
					sea += biome.is(BiomeTags.IS_OCEAN) ? 1 : 0;
					land += biome.is(BiomeTags.IS_FOREST) || biome.is(Biomes.PLAINS) ? 1 : 0;
				}
				if (sea >= 14 && land >= 22 && !at(biomes, x, z).is(BiomeTags.IS_OCEAN)) {
					return new BlockPos(x, 0, z);
				}
			}
		}
		throw new IllegalStateException("no coast");
	}

	/** Times each tick of a level, each goal of the animals it is given, and samples where the time goes. */
	private static final class Stopwatch {
		private final ServerLevel level;
		private final Thread server = Thread.currentThread();
		private final List<Long> ticks = new ArrayList<>();
		private final Map<String, long[]> goals = new HashMap<>();
		private final Map<String, Integer> searches = new HashMap<>();
		private final Map<String, Integer> places = new HashMap<>();
		private String what = "";
		private long began;
		private int samples;
		private long collecting;
		private volatile boolean inTick;
		private volatile boolean measuring;
		private volatile boolean finished;

		Stopwatch(ServerLevel level) {
			this.level = level;
			ServerTickEvents.START_LEVEL_TICK.register(ticked -> {
				if (ticked == this.level && measuring) {
					began = System.nanoTime();
					inTick = true;
				}
			});
			ServerTickEvents.END_LEVEL_TICK.register(ticked -> {
				if (ticked == this.level && inTick) {
					inTick = false;
					ticks.add(System.nanoTime() - began);
				}
			});
			Thread sampler = new Thread(this::sample, "survey sampler");
			sampler.setDaemon(true);
			sampler.start();
		}

		void start(String what) {
			this.what = what;
			ticks.clear();
			collecting = garbage();
			synchronized (searches) {
				searches.clear();
				places.clear();
				samples = 0;
			}
			goals.clear();
			measuring = true;
		}

		private static long garbage() {
			return ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(bean -> bean.getCollectionTime()).sum();
		}

		void stop() {
			finished = true;
		}

		private void sample() {
			while (!finished) {
				try {
					Thread.sleep(1);
				} catch (InterruptedException e) {
					return;
				}
				if (inTick) {
					StackTraceElement[] stack = server.getStackTrace();
					if (inTick) {
						synchronized (searches) {
							count(stack);
						}
					}
				}
			}
		}

		private void count(StackTraceElement[] stack) {
			samples++;
			String search = null;
			String place = null;
			for (StackTraceElement frame : stack) {
				String method = frame.getMethodName();
				String owner = frame.getClassName().substring(frame.getClassName().lastIndexOf('.') + 1);
				if (search == null) {
					search = switch (method) {
						case "findPath" -> "finding a path";
						case "getEntities", "getEntitiesOfClass", "getNearestEntity", "getNearestPlayer" -> "looking for entities";
						case "pushEntities" -> "pushing each other";
						case "tickChunk", "tickChunks" -> "chunks and weather";
						case "travel" -> "moving";
						default -> null;
					};
				}
				if (place == null && frame.getClassName().startsWith("com.vailor.wilds") && !owner.startsWith("SurveyTest")) {
					place = owner + "." + method;
				}
			}
			searches.merge(search == null ? "other" : search, 1, Integer::sum);
			if (place != null) {
				places.merge(place, 1, Integer::sum);
			}
		}

		void report(long alive) {
			measuring = false;
			long[] sorted = ticks.stream().mapToLong(Long::longValue).sorted().toArray();
			double mean = Arrays.stream(sorted).average().orElse(0) / 1e6;
			LOG.info("SURVEY {}: {} alive after {} ticks; average {} ms, median {}, 99 of 100 below {}, worst {}", what, alive,
					sorted.length, round(mean), round(sorted[sorted.length / 2] / 1e6), round(sorted[sorted.length * 99 / 100] / 1e6),
					round(sorted[sorted.length - 1] / 1e6));
			List<Long> slowest = ticks.stream().sorted(Comparator.reverseOrder()).limit(6).toList();
			LOG.info("SURVEY {}: slowest ticks {}, garbage collection {} ms in all, all goals together {} ms a tick", what,
					slowest.stream().map(tick -> "no. " + ticks.indexOf(tick) + " " + round(tick / 1e6) + " ms").collect(Collectors.joining(", ")),
					garbage() - collecting, round(goals.values().stream().mapToLong(sum -> sum[0]).sum() / 1e6 / sorted.length));
			synchronized (searches) {
				LOG.info("SURVEY {}: by kind of work, ms a tick: {}", what, shares(searches, mean, 8));
				LOG.info("SURVEY {}: by place in our code, ms a tick: {}", what, shares(places, mean, 14));
			}
			LOG.info("SURVEY {}: goals, ms a tick (worst single call ms): {}", what, goals.entrySet().stream()
					.sorted(Comparator.comparingLong(entry -> -entry.getValue()[0])).limit(14)
					.map(entry -> entry.getKey() + " " + round(entry.getValue()[0] / 1e6 / sorted.length)
							+ " (" + round(entry.getValue()[1] / 1e6) + ")")
					.collect(Collectors.joining(", ")));
		}

		private String shares(Map<String, Integer> counts, double mean, int most) {
			return counts.entrySet().stream().sorted(Comparator.comparingInt(entry -> -entry.getValue())).limit(most)
					.map(entry -> entry.getKey() + " " + round(mean * entry.getValue() / Math.max(1, samples)))
					.collect(Collectors.joining(", "));
		}

		/** Puts a timer round every goal of an animal. */
		void time(Mob mob) {
			wrap(mob, mob.getGoalSelector());
			try {
				var field = Mob.class.getDeclaredField("targetSelector");
				field.setAccessible(true);
				wrap(mob, (GoalSelector) field.get(mob));
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}

		private void wrap(Mob mob, GoalSelector selector) {
			List<WrappedGoal> before = List.copyOf(selector.getAvailableGoals());
			selector.removeAllGoals(goal -> true);
			for (WrappedGoal goal : before) {
				String type = goal.getGoal().getClass().getName();
				selector.addGoal(goal.getPriority(), new Timed(goal.getGoal(),
						name(mob.getType()) + ":" + type.substring(type.lastIndexOf('.') + 1)));
			}
		}

		private final class Timed extends Goal {
			private final Goal goal;
			private final String name;

			Timed(Goal goal, String name) {
				this.goal = goal;
				this.name = name;
				setFlags(goal.getFlags());
			}

			private void add(long since) {
				if (measuring) {
					long took = System.nanoTime() - since;
					long[] sum = goals.computeIfAbsent(name, key -> new long[2]);
					sum[0] += took;
					sum[1] = Math.max(sum[1], took);
				}
			}

			@Override
			public boolean canUse() {
				long since = System.nanoTime();
				boolean can = goal.canUse();
				add(since);
				return can;
			}

			@Override
			public boolean canContinueToUse() {
				long since = System.nanoTime();
				boolean can = goal.canContinueToUse();
				add(since);
				return can;
			}

			@Override
			public boolean isInterruptable() {
				return goal.isInterruptable();
			}

			@Override
			public boolean requiresUpdateEveryTick() {
				return goal.requiresUpdateEveryTick();
			}

			@Override
			public void start() {
				long since = System.nanoTime();
				goal.start();
				add(since);
			}

			@Override
			public void stop() {
				goal.stop();
			}

			@Override
			public void tick() {
				long since = System.nanoTime();
				goal.tick();
				add(since);
			}
		}
	}

	// ---- What can spawn where ----

	@GameTest
	public void spawnsOfEveryBiome(GameTestHelper helper) {
		if (isAskedFor()) {
			var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
			for (ResourceKey<Biome> key : biomes.listElementIds().sorted(Comparator.comparing(ResourceKey::identifier)).toList()) {
				MobSpawnSettings settings = biomes.getOrThrow(key).value().getAttributes()
						.applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
				for (MobCategory category : MobCategory.values()) {
					String list = settings.getMobsToSpawn(category).unwrap().stream()
							.map(entry -> EntityType.getKey(entry.value().type()) + " " + entry.weight() + " "
									+ entry.value().count().minInclusive() + "-" + entry.value().count().maxInclusive())
							.collect(Collectors.joining("; "));
					if (!list.isEmpty() && category != MobCategory.MONSTER) {
						LOG.info("SURVEY SPAWNS|{}|{}|{}", key.identifier().getPath(), category.getName(), list);
					}
				}
			}
		}
		helper.succeed();
	}

	// ---- Who lives there ----

	private static final int LIVED_FOR = 3000;
	private static final List<ResourceKey<Biome>> LANDS = List.of(Biomes.PLAINS, Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.DARK_FOREST,
			Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.SNOWY_PLAINS, Biomes.SAVANNA, Biomes.JUNGLE, Biomes.BAMBOO_JUNGLE,
			Biomes.DESERT, Biomes.BADLANDS, Biomes.SWAMP, Biomes.MEADOW, Biomes.WINDSWEPT_HILLS, Biomes.WARM_OCEAN, Biomes.FROZEN_OCEAN);
	private static final List<ResourceKey<Biome>> OPEN_COUNTRY = List.of(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW,
			Biomes.WINDSWEPT_HILLS, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
	private static final List<ResourceKey<Biome>> WOODS = List.of(Biomes.MANGROVE_SWAMP, Biomes.OLD_GROWTH_PINE_TAIGA,
			Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.SNOWY_TAIGA, Biomes.WINDSWEPT_FOREST, Biomes.DAPPLED_FOREST, Biomes.CHERRY_GROVE);
	private static final List<ResourceKey<Biome>> SEAS = List.of(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN,
			Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN,
			Biomes.DEEP_COLD_OCEAN, Biomes.DEEP_FROZEN_OCEAN);

	@GameTest(maxTicks = LIVED_FOR + 200, environment = Animals.DAY)
	public void lifeInRealLandscapes(GameTestHelper helper) {
		life(helper, LANDS, 4);
	}

	@GameTest(maxTicks = LIVED_FOR + 200, environment = Animals.DAY)
	public void livesInOpenCountry(GameTestHelper helper) {
		life(helper, OPEN_COUNTRY, 8);
	}

	@GameTest(maxTicks = LIVED_FOR + 200, environment = Animals.DAY)
	public void livesInWoods(GameTestHelper helper) {
		life(helper, WOODS, 8);
	}

	@GameTest(maxTicks = LIVED_FOR + 200, environment = Animals.DAY)
	public void livesInTheSea(GameTestHelper helper) {
		life(helper, SEAS, 6);
	}

	private static void life(GameTestHelper helper, List<ResourceKey<Biome>> lands, int wanted) {
		if (!isAskedFor()) {
			helper.succeed();
			return;
		}
		ServerLevel level = real(helper);
		level.getServer().getPlayerList().setViewDistance(7);
		level.getServer().getPlayerList().setSimulationDistance(7);
		Map<TestPlayer, String> places = new HashMap<>();
		int old = 0;
		for (ResourceKey<Biome> land : lands) {
			List<BlockPos> found = middleOf(level, land, wanted);
			if (found.size() < wanted) {
				LOG.info("SURVEY LIFE only {} places of {} found", found.size(), land.identifier().getPath());
			}
			for (BlockPos pos : found) {
				old += level.getChunk(pos).getInhabitedTime() > 0 ? 1 : 0;
				places.put(visit(helper, level, pos), land.identifier().getPath());
			}
		}
		LOG.info("SURVEY LIFE {} of {} places were lived in before: their animals may be from an earlier run", old, places.size());
		for (int now : new int[] {200, LIVED_FOR}) {
			helper.runAfterDelay(now, () -> places.forEach((player, land) -> {
				Map<String, Integer> all = new TreeMap<>();
				for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(80))) {
					if (mob.getType().getCategory() != MobCategory.MONSTER) {
						all.merge((mob instanceof WildAnimal ? "*" : "") + name(mob.getType()), 1, Integer::sum);
					}
				}
				LOG.info("SURVEY LIFE|{}|tick {}|{}", land, now, all);
			}));
		}
		helper.runAfterDelay(LIVED_FOR + 20, () -> {
			places.keySet().forEach(TestPlayer::leave);
			helper.succeed();
		});
	}

	private static List<BlockPos> middleOf(ServerLevel level, ResourceKey<Biome> land, int wanted) {
		NoiseBiomeResolver biomes = resolver(level);
		List<BlockPos> found = new ArrayList<>();
		for (int x = -12000; x < 12000 && found.size() < wanted; x += 64) {
			for (int z = -12000; z < 12000 && found.size() < wanted; z += 64) {
				BlockPos pos = new BlockPos(x, 0, z);
				boolean all = found.stream().allMatch(other -> other.distManhattan(pos) > 1500);
				for (int side = 0; side < 9 && all; side++) {
					all = at(biomes, x + (side % 3 - 1) * 40, z + (side / 3 - 1) * 40).is(land);
				}
				if (all) {
					found.add(pos);
				}
			}
		}
		return found;
	}

	// ---- Shared ----

	private static ServerLevel real(GameTestHelper helper) {
		return helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
				Identifier.fromNamespaceAndPath("vailor_wilds_test", "real")));
	}

	private static TestPlayer visit(GameTestHelper helper, ServerLevel level, BlockPos pos) {
		TestPlayer player = TestPlayer.join(helper, 1, 1, 1);
		player.getAbilities().invulnerable = true;
		level.getChunk(pos);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
		player.teleportTo(level, pos.getX() + 0.5, y, pos.getZ() + 0.5, Set.of(), 0, 0, true);
		player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
		player.setNoGravity(true);
		return player;
	}

	private static List<EntityType<?>> ours() {
		return BuiltInRegistries.ENTITY_TYPE.stream()
				.filter(type -> EntityType.getKey(type).getNamespace().equals("vailor_wilds") && type.getCategory() != MobCategory.MISC)
				.sorted(Comparator.comparing(SurveyTest::name)).collect(Collectors.toList());
	}

	private static String name(EntityType<?> type) {
		return EntityType.getKey(type).getPath();
	}

	private static double round(double number) {
		return Math.round(number * 1000) / 1000.0;
	}

	private static net.minecraft.core.Holder<Biome> at(NoiseBiomeResolver biomes, int x, int z) {
		return biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(68), QuartPos.fromBlock(z));
	}

	private static NoiseBiomeResolver resolver(ServerLevel level) {
		return level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
	}
}
