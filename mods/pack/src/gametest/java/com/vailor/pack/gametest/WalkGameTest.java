package com.vailor.pack.gametest;

import com.vailor.pack.gametest.RealWorld.Walker;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Ten minutes of five players far apart in the Overworld, a night among them. It needs no mod, so that the same walk with
 * {@code -Pwithout=} all of them tells what ours really cost: {@code -Ptests='walk_game_test_far*'}, or {@code near} with a
 * simulation distance of 6 instead of 10.
 */
public final class WalkGameTest {
	private static final Logger LOG = LoggerFactory.getLogger("Walk");
	private static final int SETTLING = 600;
	private static final int A_MINUTE = 1200;
	private static final int HALF = 64;
	/** Dread's are too rare for ten minutes, so they are brought. */
	private static final List<String> DREAD = List.of("semblant", "tarrier", "snuffwick", "undermire");

	static {
		RealWorld.beginsAnew();
	}

	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = SETTLING + 10 * A_MINUTE + 100)
	public void farAroundLives(GameTestHelper helper) {
		walk(helper, 10);
	}

	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = SETTLING + 10 * A_MINUTE + 100)
	public void nearAroundLives(GameTestHelper helper) {
		walk(helper, 6);
	}

	private static void walk(GameTestHelper helper, int simulated) {
		if (!RealWorld.isAskedFor("walk_game_test")) {
			helper.succeed();
			return;
		}
		ServerLevel level = RealWorld.of(helper);
		level.getServer().getPlayerList().setSimulationDistance(simulated);
		helper.assertTrue(level == level.getServer().overworld(), "the Overworld is not a generated one");
		List<BlockPos> places = new ArrayList<>(RealWorld.stretches(level, biome -> biome.is(Biomes.PLAINS), 96, 1));
		places.addAll(RealWorld.stretches(level, biome -> biome.is(BiomeTags.IS_FOREST), 96, 1));
		places.addAll(RealWorld.stretches(level, biome -> biome.is(BiomeTags.IS_SAVANNA), 96, 1));
		places.addAll(RealWorld.stretches(level, biome -> biome.is(Biomes.SWAMP), 64, 1));
		places.addAll(RealWorld.stretches(level, biome -> biome.is(Biomes.PALE_GARDEN), 32, 1));
		helper.assertValueEqual(places.size(), 5, "places to walk");
		LOG.info("METER distance {}, places {}", simulated, places);
		List<Walker> players = new ArrayList<>();
		places.forEach(place -> players.add(Walker.join(level, place, "walker" + players.size())));
		helper.onEachTick(() -> {
			for (int i = 0; i < players.size(); i++) {
				players.get(i).walk(places.get(i), HALF, helper.getTick());
			}
		});
		helper.runAfterDelay(SETTLING, () -> {
			LOG.info("METER memory at the start: {} MB", Meter.memory());
			Meter.start();
		});
		for (int minute = 0; minute <= 10; minute += 2) {
			int now = minute;
			helper.runAfterDelay(SETTLING + 1L + (long) minute * A_MINUTE, () -> LOG.info("METER minute {} (dark {}): {}", now, level.isDarkOutside(), Meter.creatures(level)));
		}
		helper.runAfterDelay(SETTLING + 6 * A_MINUTE, () -> players.forEach(player -> DREAD.forEach(kind -> bring(level, player.blockPosition().offset(24, 0, 8 * DREAD.indexOf(kind)), kind))));
		helper.runAfterDelay(SETTLING + 10 * A_MINUTE + 10, () -> {
			Meter.stop();
			LOG.info("METER memory at the end: {} MB", Meter.memory());
			players.forEach(Walker::leave);
			helper.succeed();
		});
	}

	private static void bring(ServerLevel level, BlockPos at, String kind) {
		BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.fromNamespaceAndPath("vailor_dread", kind)).ifPresent(type -> {
			if (type.create(level, EntitySpawnReason.EVENT) instanceof Mob mob) {
				BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
				mob.snapTo(top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 0, 0);
				LOG.info("METER brought {}: {}", kind, level.addFreshEntity(mob));
			}
		});
	}
}
