package com.vailor.refrain.gametest;

import com.vailor.refrain.domain.Color;
import com.vailor.refrain.domain.Haunt;
import com.vailor.refrain.domain.Rarity;
import com.vailor.refrain.infrastructure.Colors;
import com.vailor.refrain.infrastructure.Land;
import com.vailor.refrain.infrastructure.Wild;
import com.vailor.refrain.infrastructure.WildAllays;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Not tests but measurements, in generated land with people who walk about in it. They run only when asked for by name.
 * {@code sample_*}: allays are brought near each walker again and again, which then do as they do in the game, and the time until they meet is taken. Together with
 * {@link Rarity} that gives how often somebody meets one. {@code live_*}: nothing is brought. Only the mod itself is at work for days on end.
 * {@code GW_LIMIT=3600 ./gradlew :refrain:runGameTest --rerun -Ptests='rates_test_sample*'}
 */
public final class RatesTest {
	private static final Logger LOG = LoggerFactory.getLogger("Rates");
	private static final String WALK = "vailor_refrain_test:walk";
	private static final int SETTLING = 900;
	private static final int EPISODE = 12_000;
	/** So many tries for each walker in each episode. More would send each other away. */
	private static final int AT_ONCE = 2;
	private static final int VISIT = 12_000;
	private static final double A_STEP = .215;

	private static boolean isAskedFor(String name) {
		return System.getProperty("fabric-api.gametest.filter", "").contains("rates_test_" + name);
	}

	@GameTest(environment = WALK, maxTicks = 100_000)
	public void sampleDappledForest(GameTestHelper helper) {
		sample(helper, Haunt.DAPPLED_FOREST, 14, 3);
	}

	@GameTest(environment = WALK, maxTicks = 100_000)
	public void sampleFlowers(GameTestHelper helper) {
		sample(helper, Haunt.FLOWERS, 14, 3);
	}

	@GameTest(environment = WALK, maxTicks = 100_000)
	public void sampleLushCaves(GameTestHelper helper) {
		sample(helper, Haunt.LUSH_CAVES, 14, 3);
	}

	@GameTest(environment = WALK, maxTicks = 200_000)
	public void liveDappledForest(GameTestHelper helper) {
		live(helper, Haunt.DAPPLED_FOREST, 14, 3 * Rarity.A_DAY, 1);
	}

	@GameTest(environment = WALK, maxTicks = 200_000)
	public void liveFlowers(GameTestHelper helper) {
		live(helper, Haunt.FLOWERS, 14, 3 * Rarity.A_DAY, 5);
	}

	@GameTest(environment = WALK, maxTicks = 200_000)
	public void liveLushCaves(GameTestHelper helper) {
		live(helper, Haunt.LUSH_CAVES, 14, 4 * VISIT, 1);
	}

	@GameTest(environment = WALK, maxTicks = 100_000)
	public void sampleCaves(GameTestHelper helper) {
		sample(helper, Haunt.CAVES, 14, 3);
	}

	@GameTest(environment = WALK, maxTicks = 200_000)
	public void liveCaves(GameTestHelper helper) {
		live(helper, Haunt.CAVES, 14, 4 * VISIT, 1);
	}

	private static void sample(GameTestHelper helper, Haunt haunt, int places, int episodes) {
		if (!isAskedFor("sample")) {
			helper.succeed();
			return;
		}
		ServerLevel level = Scene.land(helper, "real");
		List<Walker> walkers = walkers(level, haunt, places);
		var dice = new SplittableRandom(17);
		Map<Allay, Walker> brought = new HashMap<>();
		List<Integer> met = new ArrayList<>();
		int[] tried = new int[1], homeless = new int[1];
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			walkers.forEach(Walker::step);
			if (tick < SETTLING) {
				return;
			}
			int now = (int) ((tick - SETTLING) % EPISODE);
			if (now == 0) {
				LOG.info("RATE {} episode {}", haunt, (tick - SETTLING) / EPISODE);
				brought.keySet().forEach(Allay::discard);
				brought.clear();
				for (int i = 0; i < AT_ONCE * walkers.size() && (tick - SETTLING) / EPISODE < episodes; i++) {
					Walker walker = walkers.get(i % walkers.size());
					BlockPos pos = Land.search(level, walker.player.blockPosition(), haunt, dice);
					tried[0]++;
					if (pos == null) {
						homeless[0]++;
					} else {
						Allay allay = Scene.allay(level, Vec3.atBottomCenterOf(pos), haunt.colors().getFirst());
						allay.setAttached(Wild.WILD, new Wild(GlobalPos.of(level.dimension(), pos), level.getGameTime()));
						brought.put(allay, walker);
					}
				}
			}
			if (now % 10 == 5) {
				brought.entrySet().removeIf(entry -> {
					boolean isMet = entry.getKey().isAlive() && entry.getValue().sees(entry.getKey());
					if (isMet) {
						met.add(now);
						entry.getKey().discard();
					}
					return isMet;
				});
			}
		});
		helper.runAfterDelay(SETTLING + (long) episodes * EPISODE + 1, () -> {
			Collections.sort(met);
			double inAVisit = met.stream().mapToDouble(time -> (VISIT - time) / (double) VISIT).sum() / tried[0];
			LOG.info("RATE {}: {} walkers, {} brought, {} found no place, {} met ({}), half of them within {} ticks; of those that come in a visit of ten minutes {} are met in it",
					haunt, walkers.size(), tried[0], homeless[0], met.size(), percent(met.size(), tried[0]), met.isEmpty() ? -1 : met.get(met.size() / 2), String.format("%.2f", inAVisit));
			for (Color color : haunt.colors()) {
				LOG.info("RATE {}: with {} a day, one is met every {} days", color, String.format("%.3f", Rarity.aDay(color)), String.format("%.1f", tried[0] / (Rarity.aDay(color) * met.size())));
			}
			walkers.forEach(walker -> walker.player.leave());
			helper.succeed();
		});
	}

	/** @param timesAsOften with so many throws for one. Who is too rare for a few dozen days is counted that way. */
	private static void live(GameTestHelper helper, Haunt haunt, int places, int ticks, int timesAsOften) {
		if (!isAskedFor("live")) {
			helper.succeed();
			return;
		}
		ServerLevel level = Scene.land(helper, "real");
		List<Walker> walkers = walkers(level, haunt, places);
		var dice = new SplittableRandom(23);
		Map<UUID, Color> came = new HashMap<>(), met = new HashMap<>();
		Set<String> visits = new HashSet<>();
		int[] most = new int[1];
		double[] atHome = new double[2];
		helper.onEachTick(() -> {
			walkers.forEach(Walker::step);
			for (int i = 1; i < timesAsOften && level.getGameTime() % Rarity.THROWN_EVERY == 0; i++) {
				WildAllays.throwFor(level, dice);
			}
			if (haunt.underground() && helper.getTick() >= SETTLING && (helper.getTick() - SETTLING) % VISIT == 0) {
				// Every visit is one to a cave where nobody was for long. Else two stay with who never goes, and no more come.
				walkers.forEach(walker -> Scene.allays(level, walker.player.position(), 200).forEach(Allay::discard));
			}
			if (helper.getTick() < SETTLING || helper.getTick() % 10 != 0) {
				return;
			}
			for (Walker walker : walkers) {
				int near = 0;
				for (Allay allay : Scene.allays(level, walker.player.position(), Rarity.CROWD)) {
					if (allay.hasAttached(Wild.WILD)) {
						near += allay.closerThan(walker.player, Rarity.CROWD) ? 1 : 0;
						came.put(allay.getUUID(), Colors.of(allay));
						if (walker.sees(allay)) {
							met.put(allay.getUUID(), Colors.of(allay));
							visits.add(walkers.indexOf(walker) + " " + (helper.getTick() - SETTLING) / VISIT);
						}
					}
				}
				most[0] = Math.max(most[0], near);
				atHome[0] += Land.around(level, walker.player) == haunt ? 1 : 0;
				atHome[1]++;
			}
		});
		helper.runAfterDelay(SETTLING + ticks, () -> {
			double days = walkers.size() * (double) ticks / Rarity.A_DAY;
			LOG.info("RATE LIVE {} ({} times as often): {} walkers, {} days in all ({} of the time in their land), came {}, met {}, visits of ten minutes with one {} of {}, most near one player {}",
					haunt, timesAsOften, walkers.size(), days, percent((int) atHome[0], (int) atHome[1]), count(came), count(met), visits.size(), walkers.size() * ticks / VISIT, most[0]);
			Scene.allays(level, Vec3.ZERO, 30_000).forEach(Allay::discard);
			walkers.forEach(walker -> walker.player.leave());
			helper.succeed();
		});
	}

	private static Map<Color, Integer> count(Map<UUID, Color> them) {
		Map<Color, Integer> count = new java.util.TreeMap<>();
		them.values().forEach(color -> count.merge(color, 1, Integer::sum));
		return count;
	}

	private static String percent(int part, int all) {
		return String.format("%.0f%%", 100.0 * part / Math.max(1, all));
	}

	/** People in as many different places, a thousand blocks from each other. */
	private static List<Walker> walkers(ServerLevel level, Haunt haunt, int wanted) {
		var land = TagKey.create(Registries.BIOME, com.vailor.refrain.RefrainMod.id("allays_in_" + haunt.name().toLowerCase(java.util.Locale.ROOT)));
		var biomes = level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
		List<Walker> walkers = new ArrayList<>();
		List<BlockPos> looked = new ArrayList<>();
		for (int x = -12_000; x < 12_000 && walkers.size() < wanted; x += 96) {
			for (int z = -12_000; z < 12_000 && walkers.size() < wanted; z += 96) {
				for (int y : haunt.underground() ? new int[] {-40, -16, 8, 32} : new int[] {80}) {
					BlockPos pos = new BlockPos(x, y, z);
					boolean all = looked.stream().allMatch(other -> other.distManhattan(pos) > 1000);
					for (int i = 0; i < 9 && all; i++) {
						int apart = haunt.underground() ? 16 : haunt == Haunt.DAPPLED_FOREST ? 40 : 64;
						all = biomes.getNoiseBiome(QuartPos.fromBlock(x + (i % 3 - 1) * apart), QuartPos.fromBlock(y), QuartPos.fromBlock(z + (i / 3 - 1) * apart)).is(land);
					}
					if (!all) {
						continue;
					}
					Walker walker = haunt.underground() ? Caver.in(level, pos, land, walkers.size()) : new Rambler(level, pos, land, walkers.size());
					if (walker != null) {
						looked.add(pos);
						walkers.add(walker);
						break;
					}
				}
			}
		}
		LOG.info("RATE {}: {} of {} places found", haunt, walkers.size(), wanted);
		return walkers;
	}

	/** Somebody who walks about without an aim, and only where these allays live. */
	private abstract static class Walker {
		final ServerLevel level;
		final TagKey<Biome> land;
		final SplittableRandom dice;
		final TestPlayer player;

		Walker(ServerLevel level, Vec3 at, TagKey<Biome> land, int seed) {
			this.level = level;
			this.land = land;
			this.dice = new SplittableRandom(seed);
			this.player = TestPlayer.join(level, at);
			// So far around them the land is awake: more than far enough for allays, and quicker.
			level.getServer().getPlayerList().setViewDistance(4);
			level.getServer().getPlayerList().setSimulationDistance(4);
			player.remembers = false;
			player.sent.clear();
		}

		abstract void step();

		void to(Vec3 pos) {
			player.setPos(pos);
			level.getChunkSource().move(player);
		}

		/** By the rule of the advancement. */
		boolean sees(Allay allay) {
			return player.closerThan(allay, Rarity.MEETS) && player.hasLineOfSight(allay);
		}
	}

	private static final class Rambler extends Walker {
		private double heading;

		Rambler(ServerLevel level, BlockPos at, TagKey<Biome> land, int seed) {
			super(level, Vec3.atBottomCenterOf(at), land, seed);
			heading = dice.nextDouble(2 * Math.PI);
		}

		@Override
		void step() {
			if (dice.nextInt(100) == 0) {
				heading += dice.nextDouble(-1, 1);
			}
			BlockPos ahead = BlockPos.containing(player.getX() + 12 * Math.cos(heading), player.getY(), player.getZ() + 12 * Math.sin(heading));
			if (!level.hasChunkAt(ahead)) {
				return;
			}
			if (!level.getBiome(ahead).is(land)) {
				heading = dice.nextDouble(2 * Math.PI);
				return;
			}
			double x = player.getX() + A_STEP * Math.cos(heading), z = player.getZ() + A_STEP * Math.sin(heading);
			to(new Vec3(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z)), z));
		}
	}

	/** Knows every floor of a cave that can be walked to, and goes from one to the next. */
	private static final class Caver extends Walker {
		private final List<BlockPos> floors;
		private final ArrayDeque<BlockPos> way = new ArrayDeque<>();

		private Caver(ServerLevel level, List<BlockPos> floors, TagKey<Biome> land, int seed) {
			super(level, Vec3.atBottomCenterOf(floors.getFirst()), land, seed);
			this.floors = floors;
		}

		/** @return null where there is no cave worth a visit */
		static Caver in(ServerLevel level, BlockPos about, TagKey<Biome> land, int seed) {
			for (int cx = -3; cx <= 3; cx++) {
				for (int cz = -3; cz <= 3; cz++) {
					level.getChunk((about.getX() >> 4) + cx, (about.getZ() >> 4) + cz);
				}
			}
			for (BlockPos pos : BlockPos.betweenClosed(about.offset(-14, -10, -14), about.offset(14, 10, 14))) {
				if (isFloor(level, pos, land)) {
					List<BlockPos> floors = reach(level, pos.immutable(), null, land).keySet().stream().toList();
					if (floors.size() > 500) {
						return new Caver(level, floors, land, seed);
					}
				}
			}
			return null;
		}

		private static boolean isFloor(ServerLevel level, BlockPos pos, TagKey<Biome> land) {
			return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null && Land.isFree(level, pos) && Land.isFree(level, pos.above())
					&& !Land.isFree(level, pos.below()) && level.getBiome(pos).is(land) && !level.canSeeSky(pos);
		}

		/** Every floor that can be walked to, each with the one before it, or all until a certain one is reached. */
		private static Map<BlockPos, BlockPos> reach(ServerLevel level, BlockPos from, BlockPos until, TagKey<Biome> land) {
			Map<BlockPos, BlockPos> before = new java.util.LinkedHashMap<>();
			var next = new ArrayDeque<BlockPos>();
			before.put(from, from);
			next.add(from);
			while (!next.isEmpty() && before.size() < 6000 && !before.containsKey(until)) {
				BlockPos here = next.remove();
				for (Direction side : Direction.Plane.HORIZONTAL) {
					for (int dy = 1; dy >= -2; dy--) {
						BlockPos there = here.relative(side).above(dy);
						if (isFloor(level, there, land)) {
							if (before.putIfAbsent(there, here) == null) {
								next.add(there);
							}
							break;
						}
					}
				}
			}
			return before;
		}

		@Override
		void step() {
			if (way.isEmpty()) {
				BlockPos to = floors.get(dice.nextInt(floors.size()));
				Map<BlockPos, BlockPos> before = reach(level, player.blockPosition(), to, land);
				for (BlockPos pos = to; before.containsKey(pos) && !before.get(pos).equals(pos); pos = before.get(pos)) {
					way.addFirst(pos);
				}
				if (way.isEmpty()) {
					return;
				}
			}
			Vec3 to = Vec3.atBottomCenterOf(way.getFirst()), rest = to.subtract(player.position());
			if (rest.length() <= A_STEP) {
				way.removeFirst();
				to(to);
			} else {
				to(player.position().add(rest.normalize().scale(A_STEP)));
			}
		}
	}
}
