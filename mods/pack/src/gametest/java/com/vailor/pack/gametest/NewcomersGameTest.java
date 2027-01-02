package com.vailor.pack.gametest;

import com.vailor.pack.gametest.RealWorld.Walker;
import com.vailor.wilds.domain.animal.Newcomers;
import com.vailor.wilds.infrastructure.ArrivingHerds;
import java.util.ArrayList;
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
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Herds that walk into land which is older than they are: real land, whose animals of ours are taken away first. */
public final class NewcomersGameTest {
	static {
		RealWorld.beginsAnew();
	}

	private static final Logger LOG = LoggerFactory.getLogger("Newcomers");
	private static final int FIVE_MINUTES = 6000;

	private record Place(String land, BlockPos middle, Walker walker) {
		/** Rivers and herds push whoever stands still, and the land only wakes around where they were last. */
		void stay(ServerLevel level) {
			if (Math.hypot(walker.getX() - middle.getX(), walker.getZ() - middle.getZ()) > 4) {
				walker.go(level, middle);
			}
		}
	}

	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = 4000)
	public void herdsComeOutOfSightAndFarFromBeds(GameTestHelper helper) {
		ServerLevel level = RealWorld.of(helper);
		Place place = places(level, "savanna", 1, Biomes.SAVANNA).getFirst();
		Walker walker = place.walker;
		BlockPos bed = walker.blockPosition().offset(30, 0, 0);
		helper.onEachTick(() -> place.stay(level));
		helper.startSequence().thenWaitUntil(() -> awake(helper, level, List.of(place))).thenExecute(() -> {
			takeOurs(level, walker);
			BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bed);
			level.setBlockAndUpdate(ground, Blocks.BED.red().defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD));
			Vec3 look = Vec3.directionFromRotation(0, walker.getYRot());
			int herds = 0, tries = 0;
			long longest = 0;
			for (; tries < 200 && Newcomers.isRoom(ArrivingHerds.livingAround(level, walker.position())); tries++) {
				long start = System.nanoTime();
				herds += ArrivingHerds.comeNear(level, walker) > 0 ? 1 : 0;
				longest = Math.max(longest, System.nanoTime() - start);
			}
			List<Mob> came = ours(level, walker);
			LOG.info("NEWCOMERS {} herds in {} tries, longest {} us: {}", herds, tries, longest / 1000, kinds(came));
			helper.assertTrue(came.size() >= Newcomers.ENOUGH, "only " + came.size() + " came in " + tries + " tries");
			for (Mob mob : came) {
				Vec3 to = mob.position().subtract(walker.position());
				helper.assertTrue(to.horizontalDistance() >= Newcomers.NEAREST - 8, mob + " came too near");
				helper.assertTrue(mob.blockPosition().distSqr(ground) >= 47 * 47, mob + " came near a bed");
			}
			helper.assertTrue(came.stream().filter(mob -> Newcomers.isInView(look.x, look.z, mob.getX() - walker.getX(), mob.getZ() - walker.getZ())).count() * 4 <= came.size(), "most of them came in view");
		}).thenExecute(() -> leave(place)).thenSucceed();
	}

	/** Not a test but a count: {@code -Ptests='newcomers_game_test_old*'}. Who is there after five minutes where nobody of ours was. */
	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = FIVE_MINUTES + 4200)
	public void oldLandFills(GameTestHelper helper) {
		if (!RealWorld.isAskedFor("newcomers_game_test_old")) {
			helper.succeed();
			return;
		}
		ServerLevel level = RealWorld.of(helper);
		List<Place> places = new ArrayList<>();
		places.addAll(places(level, "plains", 2, Biomes.PLAINS));
		places.addAll(places(level, "forest", 2, Biomes.FOREST, Biomes.BIRCH_FOREST));
		places.addAll(places(level, "savanna", 2, Biomes.SAVANNA));
		helper.onEachTick(() -> places.forEach(place -> place.stay(level)));
		helper.startSequence().thenWaitUntil(() -> awake(helper, level, places)).thenExecute(() -> places.forEach(place -> {
			LOG.info("NEWCOMERS {} as new land has it: {}", place.land, kinds(ours(level, place.walker)));
			takeOurs(level, place.walker);
		})).thenExecuteAfter(FIVE_MINUTES, () -> places.forEach(place -> {
			LOG.info("NEWCOMERS {} after five minutes: {}", place.land, kinds(ours(level, place.walker)));
		})).thenExecute(() -> places.forEach(NewcomersGameTest::leave)).thenSucceed();
	}

	private static void leave(Place place) {
		place.walker.leave();
	}

	private static void awake(GameTestHelper helper, ServerLevel level, List<Place> places) {
		for (Place place : places) {
			long asleep = ChunkPos.rangeClosed(ChunkPos.containing(place.middle), 6).filter(chunk -> !level.isPositionEntityTicking(chunk.getMiddleBlockPosition(0))).count();
			helper.assertTrue(asleep == 0, asleep + " chunks still asleep around the " + place.land + " at " + place.middle.toShortString() + ", walker at " + place.walker.blockPosition().toShortString());
		}
	}

	@SafeVarargs
	private static List<Place> places(ServerLevel level, String land, int wanted, ResourceKey<Biome>... biomes) {
		return RealWorld.stretches(level, biome -> List.of(biomes).stream().anyMatch(biome::is), 96, wanted).stream()
				.map(middle -> new Place(land, middle, Walker.join(level, middle, "walker" + UUID.randomUUID().toString().substring(0, 6)))).toList();
	}

	private static List<Mob> ours(ServerLevel level, Walker walker) {
		return level.getEntitiesOfClass(Mob.class, new AABB(walker.position(), walker.position()).inflate(112), mob -> mob.getType().getCategory() == MobCategory.CREATURE
				&& EntityType.getKey(mob.getType()).getNamespace().equals("vailor_wilds"));
	}

	private static void takeOurs(ServerLevel level, Walker walker) {
		ours(level, walker).forEach(Mob::discard);
	}

	private static Map<String, Integer> kinds(List<Mob> mobs) {
		Map<String, Integer> kinds = new TreeMap<>();
		mobs.forEach(mob -> kinds.merge(EntityType.getKey(mob.getType()).getPath(), 1, Integer::sum));
		return kinds;
	}
}
