package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.domain.coast.Arrival;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Where the larger animals of the dry country appear. One group at most far and wide, for a desert is empty. */
final class DrylifeSpawning {
	private static final TagKey<Block> GROUND = AnimalType.blockTag("dry_animals_live_on");
	private static final int UNDER_THE_SKY = 8;
	private static final double APART = 96;
	private static final double GROUP = 16;
	private static final int SLOPE_WITHIN = 5;
	private static final int STEEP = 2;
	/** How many groups are turned away for each that comes, plus one, while land is lived in. */
	private static final int LATER_ONE_IN = 4;

	private DrylifeSpawning() {
	}

	static boolean prowls(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return isOpenGround(level, reason, pos) && (EntitySpawnReason.isSpawner(reason) || isWelcome(type, level, reason, pos));
	}

	/** Only where the land rises or falls close by. */
	static boolean onSlopes(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return isOpenGround(level, reason, pos)
				&& (EntitySpawnReason.isSpawner(reason) || isWelcome(type, level, reason, pos) && isSlope(level, pos));
	}

	/** Dry country has no grass, which is where animals usually appear. */
	private static boolean isOpenGround(ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos) {
		return level.getBlockState(pos.below()).is(GROUND) && (EntitySpawnReason.isSpawner(reason) || level.getRawBrightness(pos, 0) > UNDER_THE_SKY);
	}

	/** The rest of a group is let in after the first. While land is being made, nobody could be seen near by. */
	private static boolean isWelcome(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos) {
		if (level instanceof WorldGenRegion) {
			return true;
		}
		var others = level.getEntities(type, AABB.ofSize(Vec3.atCenterOf(pos), 2 * APART, 96, 2 * APART), animal -> true);
		return others.isEmpty() ? reason != EntitySpawnReason.NATURAL
						|| Arrival.comes(level.getLevel().getSeed(), level.getLevel().getGameTime(), 0, 0, LATER_ONE_IN)
				: others.stream().allMatch(other -> other.tickCount < 2 && other.blockPosition().closerThan(pos, GROUP));
	}

	private static boolean isSlope(ServerLevelAccessor level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos there = pos.relative(side, SLOPE_WITHIN);
			if (mayLookAt(level, pos, there)
					&& Math.abs(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, there.getX(), there.getZ()) - pos.getY()) >= STEEP) {
				return true;
			}
		}
		return false;
	}

	/** Never into the next chunk while land is being made. */
	private static boolean mayLookAt(ServerLevelAccessor level, BlockPos from, BlockPos pos) {
		return level instanceof WorldGenRegion
				? SectionPos.blockToSectionCoord(from.getX()) == SectionPos.blockToSectionCoord(pos.getX())
						&& SectionPos.blockToSectionCoord(from.getZ()) == SectionPos.blockToSectionCoord(pos.getZ())
				: level.hasChunkAt(pos);
	}
}
