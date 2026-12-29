package com.vailor.encore.infrastructure.animal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;

/** Reading the ground and the water around an animal. */
public final class Places {
	/** Any dry ground, ice included, where the game itself lets only polar bears appear. */
	public static final SpawnPlacementType ON_SHORE = (level, pos, type) -> isDryGround(level, pos.below());
	private static final int BANK = 5;

	private Places() {
	}

	public static boolean isWater(LevelReader level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	/** Something to stand on with room above it, out of the water. */
	public static boolean isDryGround(LevelReader level, BlockPos ground) {
		return level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP) && isOpen(level, ground.above()) && isOpen(level, ground.above(2));
	}

	private static boolean isOpen(LevelReader level, BlockPos pos) {
		return level.getFluidState(pos).isEmpty() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	/** Never into the next chunk while land is being made: that one may not be finished, and the game logs an error for every look. */
	private static boolean mayLookAt(LevelReader level, BlockPos from, BlockPos pos) {
		return level instanceof WorldGenRegion
				? SectionPos.blockToSectionCoord(from.getX()) == SectionPos.blockToSectionCoord(pos.getX())
						&& SectionPos.blockToSectionCoord(from.getZ()) == SectionPos.blockToSectionCoord(pos.getZ())
				: level.hasChunkAt(pos);
	}

	/** Dry ground with water beside it at the same height or one below, looking only along the four sides. */
	public static boolean isShore(LevelReader level, BlockPos ground, int range) {
		// The cheap questions first: most blocks an animal searches are air or water.
		if (level.isEmptyBlock(ground) || isWater(level, ground) || !isDryGround(level, ground)) {
			return false;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int distance = 1; distance <= range; distance++) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				for (int down = 0; down <= 1; down++) {
					pos.setWithOffset(ground, side.getStepX() * distance, -down, side.getStepZ() * distance);
					if (mayLookAt(level, ground, pos) && isWater(level, pos)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** At sea level, close to the water. Two tries in three fail, for these animals are often alone in their biome. */
	public static boolean spawnsOnShore(ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return EntitySpawnReason.isSpawner(reason)
				|| Math.abs(pos.getY() - level.getSeaLevel()) <= 4 && isShore(level, pos.below(), BANK) && random.nextInt(3) == 0;
	}

	/** Home is where it first stood. A leash or a boat can move it for good. Call it every tick. */
	public static void settle(Mob mob, int range) {
		if (mob.isLeashed()) {
			mob.clearHome();
		} else if (!mob.hasHome() || !mob.getHomePosition().closerToCenterThan(mob.position(), 2.0 * range)) {
			mob.setHomeTo(mob.blockPosition(), range);
		}
	}
}
