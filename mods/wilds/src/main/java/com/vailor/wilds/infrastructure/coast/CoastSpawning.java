package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.domain.coast.Arrival;
import com.vailor.wilds.domain.coast.HomeWater;
import com.vailor.wilds.infrastructure.kit.Spawning;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Where the animals of the coast appear. Their groups come whole or not at all, and never where there are plenty already. */
final class CoastSpawning {
	private static final int SHALLOWEST = 3;
	private static final int DEEPEST = 22;
	private static final int KELP_GROWS_DOWN_TO = 24;
	private static final int STRETCH = 64;
	private static final int OFFSHORE = 16;
	private static final int COAST_WITHIN = 80;
	private static final double GROUP = 16;
	private static final double SHOALS_APART = 48;

	private CoastSpawning() {
	}

	/** On sand or rock at sea level, close to the water. Beaches are narrow, so no group is turned away for any other reason. */
	static boolean onTheBeach(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		return EntitySpawnReason.isSpawner(reason) || Math.abs(pos.getY() - level.getSeaLevel()) <= 4 && Spawning.isBank(level, pos.below(), 10)
				&& hasRoom(type, level, pos, 6);
	}

	/** At the surface over kelp, not far from land, and one family at most far and wide. The rest of it is let in after the first. */
	static boolean amongTheKelp(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		if (!Shore.isWater(level, pos)) {
			return false;
		}
		if (EntitySpawnReason.isSpawner(reason)) {
			return true;
		}
		int depth = level.getSeaLevel() - pos.getY();
		if (depth < 0 || depth > 3 || !level.isEmptyBlock(pos.atY(level.getSeaLevel()))) {
			return false;
		}
		// While land is being made nobody could be seen near by. They come later, as the first players look on.
		return !(level instanceof WorldGenRegion) && (joins(type, level, pos, 4) || HomeWater.isMiddle(pos.getX(), pos.getZ())
				&& around(type, level, pos, HomeWater.APART).isEmpty() && isOverKelp(level, pos) && isOffTheCoast(level, pos));
	}

	/** Beside some of its kind that have just arrived and still have room for company. */
	private static boolean joins(EntityType<? extends Animal> type, ServerLevelAccessor level, BlockPos pos, int most) {
		if (level instanceof WorldGenRegion) {
			return false;
		}
		var others = around(type, level, pos, GROUP);
		return !others.isEmpty() && others.size() < most && others.stream().allMatch(other -> other.tickCount < 2);
	}

	private static List<? extends Animal> around(EntityType<? extends Animal> type, ServerLevelAccessor level, BlockPos pos, double reach) {
		return level.getEntities(type, AABB.ofSize(Vec3.atCenterOf(pos), 2 * reach, 48, 2 * reach), animal -> true);
	}

	static boolean inTheBlue(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		int depth = level.getSeaLevel() - pos.getY();
		return Shore.isWater(level, pos) && Shore.isWater(level, pos.above()) && (EntitySpawnReason.isSpawner(reason)
				|| joins(type, level, pos, 7) || depth >= SHALLOWEST && depth <= DEEPEST && comes(level, reason, pos, 2)
						&& around(type, level, pos, SHOALS_APART).isEmpty());
	}

	/** The game makes one group at a time: all of it in one tick, or all of it in one new chunk. */
	private static boolean comes(ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, int oneIn) {
		boolean growing = reason == EntitySpawnReason.CHUNK_GENERATION;
		return Arrival.comes(level.getLevel().getSeed(), growing ? 0 : level.getLevel().getGameTime(),
				growing ? SectionPos.blockToSectionCoord(pos.getX()) : 0, growing ? SectionPos.blockToSectionCoord(pos.getZ()) : 0, oneIn);
	}

	/** The last group may still go a few over {@code most}. */
	private static boolean hasRoom(EntityType<? extends Animal> type, ServerLevelAccessor level, BlockPos pos, int most) {
		return level instanceof WorldGenRegion
				|| level.getEntities(type, AABB.ofSize(Vec3.atCenterOf(pos), 2 * STRETCH, 48, 2 * STRETCH), animal -> true).size() < most;
	}

	/** Never into the next chunk while land is being made. */
	private static boolean mayLookAt(ServerLevelAccessor level, BlockPos from, BlockPos pos) {
		return level instanceof WorldGenRegion
				? SectionPos.blockToSectionCoord(from.getX()) == SectionPos.blockToSectionCoord(pos.getX())
						&& SectionPos.blockToSectionCoord(from.getZ()) == SectionPos.blockToSectionCoord(pos.getZ())
				: level.hasChunkAt(pos);
	}

	private static boolean isOverKelp(ServerLevelAccessor level, BlockPos from) {
		for (int dx = -6; dx <= 6; dx += 3) {
			for (int dz = -6; dz <= 6; dz += 3) {
				BlockPos.MutableBlockPos pos = from.offset(dx, 0, dz).mutable();
				if (!mayLookAt(level, from, pos)) {
					continue;
				}
				for (int down = 0; down < KELP_GROWS_DOWN_TO && Shore.isWater(level, pos); down++, pos.move(0, -1, 0)) {
					if (Shore.isKelp(level.getBlockState(pos))) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** Asks what kind of land is planned there, for while land is being made there is nothing yet to look at. */
	private static boolean isOffTheCoast(ServerLevelAccessor level, BlockPos from) {
		NoiseBiomeResolver biomes = level.getLevel().getChunkSource().getGenerator().getBiomeSource()
				.createUncachedResolver(level.getLevel().getChunkSource().randomState());
		for (int far = OFFSHORE; far <= COAST_WITHIN; far += OFFSHORE) {
			for (int side = 0; side < 8; side++) {
				int x = from.getX() + (int) Math.round(far * Math.cos(side * Math.PI / 4));
				int z = from.getZ() + (int) Math.round(far * Math.sin(side * Math.PI / 4));
				if (!biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(level.getSeaLevel()), QuartPos.fromBlock(z))
						.is(BiomeTags.IS_OCEAN)) {
					return true;
				}
			}
		}
		return false;
	}
}
