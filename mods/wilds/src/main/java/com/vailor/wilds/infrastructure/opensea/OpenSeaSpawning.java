package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.infrastructure.kit.Spawning;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements.SpawnPredicate;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Where the animals of the open sea may appear. Most tries fail: vanilla squid and fish stay the commonest. */
final class OpenSeaSpawning {
	private static final int GIANT_NEEDS = 6;
	private static final double GIANTS_APART = 80;
	private static final double GROUP = 16;
	private static final int SQUID_NEEDS = 15;
	private static final int NEAR_GROUND = 6;
	private static final int OCTOPUS_DEEPEST = 30;
	private static final int FLOOR_WITHIN = 20;
	private static final int REEF_WITHIN = 6;
	private static final int STONE_WITHIN = 2;

	private OpenSeaSpawning() {
	}

	/**
	 * In open sea. Only one try in so many brings the first of a group, but those that come with it are let in,
	 * or a group would hardly ever be complete: the game asks for each of them.
	 *
	 * @param most how many keep together
	 */
	static <T extends OpenSeaAnimal> SpawnPredicate<T> inGroups(Class<T> kind, int oneIn, int most) {
		return (type, level, reason, pos, random) -> EntitySpawnReason.isSpawner(reason) ? Spawning.inOpenSea(type, level, reason, pos, random)
				: joins(kind, level, pos, most) || random.nextInt(oneIn) == 0 && Spawning.inOpenSea(type, level, reason, pos, random)
						&& around(kind, level, pos, GROUP).isEmpty();
	}

	private static <T extends OpenSeaAnimal> List<T> around(Class<T> kind, ServerLevelAccessor level, BlockPos pos, double reach) {
		return level.getEntitiesOfClass(kind, AABB.ofSize(Vec3.atCenterOf(pos), 2 * reach, 2 * reach, 2 * reach));
	}

	/** Under water, beside one of its kind that has just arrived and still has room for company. */
	private static boolean joins(Class<? extends OpenSeaAnimal> kind, ServerLevelAccessor level, BlockPos pos, int most) {
		if (level.getSeaLevel() - pos.getY() < 3 || !OpenWater.isWater(level, pos) || !OpenWater.isWater(level, pos.above())) {
			return false;
		}
		var others = around(kind, level, pos, GROUP);
		return !others.isEmpty() && others.size() < most && others.stream().allMatch(other -> other.tickCount < 2);
	}

	/** Water deep enough to turn in, and no other giant far and wide except the one it comes with. */
	static boolean aloneInTheDeep(EntityType<WhaleShark> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (EntitySpawnReason.isSpawner(reason)) {
			return Spawning.inOpenSea(type, level, reason, pos, random);
		}
		return joins(WhaleShark.class, level, pos, 2) || Spawning.inOpenSea(type, level, reason, pos, random)
				&& OpenWater.isWater(level, pos.below(GIANT_NEEDS)) && OpenWater.isWater(level, pos.above(3))
				&& around(WhaleShark.class, level, pos, GIANTS_APART).isEmpty();
	}

	/**
	 * Far down, or close to the ground where the sea is not so deep, and no other of its kind far and wide.
	 *
	 * @param under blocks below the surface that are deep enough anywhere
	 * @param oneIn how many good places it takes for one of them, on average
	 */
	static <T extends DeepSquid> SpawnPredicate<T> inTheDark(Class<T> kind, int under, int oneIn) {
		return (type, level, reason, pos, random) -> {
			if (!OpenWater.isWater(level, pos) || !OpenWater.isWater(level, pos.above())) {
				return false;
			}
			if (EntitySpawnReason.isSpawner(reason)) {
				return true;
			}
			int depth = level.getSeaLevel() - pos.getY();
			// The sea itself, not a flooded cave below it.
			return depth >= SQUID_NEEDS && random.nextInt(oneIn) == 0 && pos.getY() >= level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ())
					&& (depth >= under || !OpenWater.isWater(level, pos.below(NEAR_GROUND)))
					&& around(kind, level, pos, GIANTS_APART).isEmpty();
		};
	}

	/** Over a coral reef in the warm ocean. Elsewhere over ground with stone about, and rarely. */
	static boolean onTheReef(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (EntitySpawnReason.isSpawner(reason)) {
			return OpenWater.isWater(level, pos);
		}
		int depth = level.getSeaLevel() - pos.getY();
		if (depth < 2 || depth > OCTOPUS_DEEPEST || !OpenWater.isWater(level, pos)) {
			return false;
		}
		boolean warm = level.getBiome(pos).is(Biomes.WARM_OCEAN);
		if (!warm && random.nextInt(3) != 0) {
			return false;
		}
		BlockPos floor = OpenWater.floor(level, pos);
		if (pos.getY() - floor.getY() > FLOOR_WITHIN) {
			return false;
		}
		int reach = warm ? REEF_WITHIN : STONE_WITHIN;
		for (BlockPos near : BlockPos.betweenClosed(floor.offset(-reach, 0, -reach), floor.offset(reach, 2, reach))) {
			if (level.hasChunkAt(near)) {
				BlockState block = level.getBlockState(near);
				if (warm ? block.is(BlockTags.CORAL_BLOCKS) || block.is(BlockTags.CORALS) : block.is(BlockTags.BASE_STONE_OVERWORLD)) {
					return true;
				}
			}
		}
		return false;
	}
}
