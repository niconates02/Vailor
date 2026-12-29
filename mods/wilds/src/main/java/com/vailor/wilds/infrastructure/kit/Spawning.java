package com.vailor.wilds.infrastructure.kit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Where animals may appear. Pick a placement and a rule that belong together. */
public final class Spawning {
	public static final SpawnPlacementType ON_LAND = SpawnPlacementTypes.ON_GROUND;
	public static final SpawnPlacementType IN_WATER = SpawnPlacementTypes.IN_WATER;
	/** On the ground or in the water: for animals of the water's edge. */
	public static final SpawnPlacementType ON_LAND_OR_IN_WATER = new SpawnPlacementType() {
		@Override
		public boolean isSpawnPositionOk(LevelReader level, BlockPos pos, @Nullable EntityType<?> type) {
			return ON_LAND.isSpawnPositionOk(level, pos, type) || IN_WATER.isSpawnPositionOk(level, pos, type);
		}

		@Override
		public BlockPos adjustSpawnPosition(LevelReader level, BlockPos candidate) {
			return ON_LAND.adjustSpawnPosition(level, candidate);
		}
	};
	private static final int BANK = 5;
	private static final int SHALLOWEST = 3;
	private static final int DEEPEST = 22;

	private Spawning() {
	}

	public static boolean onGrass(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		return Animal.checkAnimalSpawnRules(type, level, reason, pos, random);
	}

	/**
	 * At the surface or on the bank, never in a cave. Often the only animal its biome offers, where
	 * spawn weight means nothing, so three tries in four fail.
	 */
	public static boolean atTheWatersEdge(EntityType<? extends Animal> type, ServerLevelAccessor level,
			EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (!EntitySpawnReason.isSpawner(reason)
				&& (pos.getY() < level.getSeaLevel() - 2 || random.nextInt(4) != 0)) {
			return false;
		}
		if (isWater(level, pos)) {
			return true;
		}
		return level.getBlockState(pos.below()).is(BlockTags.SUBSTRATE_OVERWORLD) && isBank(level, pos.below(), BANK)
				|| level.getBlockState(pos.below()).is(BlockTags.SAND) && isBank(level, pos.below(), BANK);
	}

	/** Open water, between a few blocks under the surface and the dark. */
	public static boolean inOpenSea(EntityType<? extends Animal> type, ServerLevelAccessor level,
			EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		int depth = level.getSeaLevel() - pos.getY();
		return isWater(level, pos) && isWater(level, pos.above()) && (EntitySpawnReason.isSpawner(reason)
				|| depth >= SHALLOWEST && depth <= DEEPEST && random.nextInt(2) == 0);
	}

	private static boolean isWater(LevelReader level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	/** Never into the next chunk while land is being made: that one may not be finished, and the game logs an error for every look. */
	private static boolean mayLookAt(LevelReader level, BlockPos from, BlockPos pos) {
		return level instanceof WorldGenRegion
				? SectionPos.blockToSectionCoord(from.getX()) == SectionPos.blockToSectionCoord(pos.getX())
						&& SectionPos.blockToSectionCoord(from.getZ()) == SectionPos.blockToSectionCoord(pos.getZ())
				: level.hasChunkAt(pos);
	}

	/** Dry ground with water beside it at the same height or one below, looking only along the four sides. */
	public static boolean isBank(LevelReader level, BlockPos ground, int range) {
		// The cheap questions first: most blocks an animal searches are air or water.
		if (level.isEmptyBlock(ground) || isWater(level, ground) || !level.getFluidState(ground.above()).isEmpty()) {
			return false;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int distance = 1; distance <= range; distance++) {
			for (int side = 0; side < 4; side++) {
				int dx = side == 0 ? distance : side == 1 ? -distance : 0;
				int dz = side == 2 ? distance : side == 3 ? -distance : 0;
				for (int dy = 0; dy >= -1; dy--) {
					pos.setWithOffset(ground, dx, dy, dz);
					if (mayLookAt(level, ground, pos) && isWater(level, pos)) {
						return true;
					}
				}
			}
		}
		return false;
	}
}
