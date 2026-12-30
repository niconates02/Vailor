package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.faceAwayFrom;
import static com.vailor.dread.gametest.DreadGameTest.remove;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;

import com.vailor.dread.domain.Dread;
import com.vailor.dread.domain.HowOften;
import com.vailor.dread.domain.Nights;
import com.vailor.dread.infrastructure.Haunts;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Wight;
import com.vailor.dread.infrastructure.Wights;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Not a test but a count: how often a wight that the dice call for finds a place in real forests, how it fares there, and from that how
 * many nights lie between two of them. It takes minutes, so it runs only when asked for: {@code -Ptests='wight_night_test_walk*'}.
 */
public final class WightNightTest {
	private static final Logger LOG = LoggerFactory.getLogger("WightNight");
	private static final List<ResourceKey<Biome>> FORESTS = List.of(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.DARK_FOREST, Biomes.TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA);
	private static final int PLACES = 4;
	private static final int SETTLING = 300;
	/** Time between two tries, in which whoever came lives and the walker walks. */
	private static final int LIVES = 600;
	private static final int ROUNDS = 6;
	private static final double A_STEP = 0.1;
	private static final int NIGHTS = 1_000_000;

	private static final class Walk {
		private final ResourceKey<Biome> land;
		private final ServerPlayer walker;
		private Wight wight;
		private int tried;
		private int came;

		private Walk(ResourceKey<Biome> land, ServerPlayer walker) {
			this.land = land;
			this.walker = walker;
		}
	}

	/** How one kind fared: ticks in which it was there, and those in which it stood at a tree. */
	private static final class Fate {
		private int came;
		private int stayed;
		private int there;
		private int peered;
	}

	@GameTest(environment = "vailor_dread_test:night_alone", maxTicks = 1_000_000)
	public void walk(GameTestHelper helper) {
		if (!System.getProperty("fabric-api.gametest.filter", "").contains("wight_night_test")) {
			helper.succeed();
			return;
		}
		var server = helper.getLevel().getServer();
		server.getPlayerList().setViewDistance(5);
		server.getPlayerList().setSimulationDistance(5);
		ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("vailor_dread_test", "real")));
		List<Walk> walks = new ArrayList<>();
		for (ResourceKey<Biome> land : FORESTS) {
			for (BlockPos middle : woods(level, land)) {
				ServerPlayer walker = survivalPlayer(helper, 0);
				walker.teleportTo(level, middle.getX() + 0.5, 100, middle.getZ() + 0.5, Set.of(), 0, 0, true);
				walker.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
				walks.add(new Walk(land, walker));
			}
		}
		Map<String, Fate> fates = new TreeMap<>();
		// Tests run faster than land is made, so time only passes while there is land all around everybody.
		int[] time = {0};
		helper.onEachTick(() -> {
			if (!walks.stream().allMatch(walk -> isThere(level, walk.walker))) {
				walks.forEach(walk -> level.getChunkSource().move(walk.walker));
				return;
			}
			int tick = time[0]++;
			if (tick == SETTLING + LIVES * ROUNDS + 10) {
				report(helper, walks, fates);
				return;
			}
			for (Walk walk : walks) {
				boolean stands = (tick - SETTLING + LIVES) % LIVES >= LIVES / 2;
				if (!stands) {
					step(level, walk.walker);
				}
				walk.walker.setHealth(walk.walker.getMaxHealth());
				Wight wight = walk.wight;
				if (wight != null && !wight.isRemoved()) {
					faceAwayFrom(walk.walker, wight.position());
					Fate fate = fates.get(wight.kind().id());
					// Those who walk on leave it no time to stand still.
					fate.there += stands ? 1 : 0;
					fate.peered += stands && wight.lean() != 0 ? 1 : 0;
				}
				if (tick >= SETTLING && (tick - SETTLING) % LIVES == 0) {
					if (wight != null) {
						fates.get(wight.kind().id()).stayed += wight.isRemoved() ? 0 : 1;
						wight.discard();
						walk.wight = null;
					}
					if (walk.tried < ROUNDS) {
						send(level, walk, fates);
					}
				}
			}
		});
	}

	private static void report(GameTestHelper helper, List<Walk> walks, Map<String, Fate> fates) {
			for (ResourceKey<Biome> land : FORESTS) {
				LOG.info("WIGHT NIGHT {}: {} of {} came", land.identifier().getPath(),
						walks.stream().filter(walk -> walk.land == land).mapToInt(walk -> walk.came).sum(), walks.stream().filter(walk -> walk.land == land).mapToInt(walk -> walk.tried).sum());
			}
			fates.forEach((kind, fate) -> LOG.info("WIGHT NIGHT {}: {} came, {} were still there after {} ticks, at a tree for {} of the time in which the walker stood",
					kind, fate.came, fate.stayed, LIVES, (double) fate.peered / Math.max(1, fate.there)));
			double finds = walks.stream().mapToInt(walk -> walk.came).sum() / (double) walks.stream().mapToInt(walk -> walk.tried).sum();
			LOG.info("WIGHT NIGHT {} of all chances find a place, so one night in {}", finds, nightsBetween(finds, helper.getLevel().getRandom()));
			walks.forEach(walk -> remove(helper, walk.walker));
			helper.succeed();
	}

	private static boolean isThere(ServerLevel level, ServerPlayer player) {
		for (int x = -48; x <= 48; x += 16) {
			for (int z = -48; z <= 48; z += 16) {
				if (!level.isPositionEntityTicking(player.blockPosition().offset(x, 0, z))) {
					return false;
				}
			}
		}
		return true;
	}

	private static void send(ServerLevel level, Walk walk, Map<String, Fate> fates) {
		walk.tried++;
		Wights.metOn(walk.walker, -100);
		walk.walker.removeAttached(Haunts.SOUGHT_OUT_AT);
		PlayerDread.set(walk.walker, Dread.CALM);
		if (Wights.sendAfter(walk.walker)) {
			walk.came++;
			walk.wight = level.getEntitiesOfClass(Wight.class, walk.walker.getBoundingBox().inflate(60)).getFirst();
			fates.computeIfAbsent(walk.wight.kind().id(), kind -> new Fate()).came++;
		}
	}

	/** Night after night of the game's dice, with its rule that no two nights run. */
	private static double nightsBetween(double finds, RandomSource random) {
		int met = 0;
		long last = -100;
		for (int night = 0; night < NIGHTS; night++) {
			for (int chance = 0; chance < 10_000 / HowOften.TICKS_BETWEEN_CHANCES && !Nights.isTooSoon(last, night); chance++) {
				if (random.nextDouble() < HowOften.WIGHT * finds) {
					met++;
					last = night;
				}
			}
		}
		return (double) NIGHTS / met;
	}

	/** Slowly eastwards, over whatever is in the way but under the leaves. */
	private static void step(ServerLevel level, ServerPlayer player) {
		BlockPos to = BlockPos.containing(player.getX() + A_STEP, 0, player.getZ());
		if (level.hasChunkAt(to)) {
			player.setPos(player.getX() + A_STEP, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, to.getX(), to.getZ()), player.getZ());
			level.getChunkSource().move(player);
		}
	}

	/** Woods with a stretch of the same land to the east of them, far from each other. */
	private static List<BlockPos> woods(ServerLevel level, ResourceKey<Biome> land) {
		var biomes = level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
		List<BlockPos> found = new ArrayList<>();
		for (int x = -16000; x < 16000 && found.size() < PLACES; x += 64) {
			for (int z = -16000; z < 16000 && found.size() < PLACES; z += 64) {
				BlockPos pos = new BlockPos(x, level.getSeaLevel(), z);
				boolean all = found.stream().allMatch(other -> other.distManhattan(pos) > 1000);
				for (int along = -32; along <= 416 && all; along += 32) {
					all = biomes.getNoiseBiome(QuartPos.fromBlock(x + along), QuartPos.fromBlock(80), QuartPos.fromBlock(z)).is(land);
				}
				if (all) {
					found.add(pos);
				}
			}
		}
		LOG.info("WIGHT NIGHT {}: {}", land.identifier().getPath(), found);
		return found;
	}
}
