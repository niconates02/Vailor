package com.vailor.encore.infrastructure.termite;

import com.mojang.serialization.MapCodec;
import com.vailor.encore.infrastructure.EncoreContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/** A mound in steps with a chimney taller than a player, a few dead logs around it, and those who gnaw at them. */
public record MoundFeature() implements Feature {
	public static final MapCodec<MoundFeature> CODEC = MapCodec.unit(MoundFeature::new);
	private static final int SLOPE = 2;
	private static final int CHIMNEY = 4;
	private static final int LOGS = 3;
	private static final int TERMITES = 2;

	@Override
	public MapCodec<MoundFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		BlockPos middle = floor(level, origin.getX(), origin.getZ());
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				BlockPos floor = floor(level, middle.getX() + x, middle.getZ() + z);
				if (Math.abs(floor.getY() - middle.getY()) >= SLOPE || !isEarth(level, floor)) {
					return false;
				}
			}
		}
		BlockState earth = EncoreContent.TERMITE_MOUND.defaultBlockState();
		column(level, middle, CHIMNEY + random.nextInt(2), earth);
		// Up to the chimney in steps, one side low and the one across from it high.
		Direction lowest = Direction.Plane.HORIZONTAL.getRandomDirection(random);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			column(level, middle.relative(side), side == lowest ? 1 : side == lowest.getOpposite() ? 3 : 2, earth);
			if (random.nextBoolean()) {
				column(level, middle.relative(side).relative(side.getClockWise()), 1, earth);
			}
		}
		for (int i = 0; i < LOGS; i++) {
			log(level, random, middle, i);
		}
		BlockPos top = middle;
		while (level.getBlockState(top.above()).is(EncoreContent.TERMITE_MOUND)) {
			top = top.above();
		}
		for (int i = 0; i < TERMITES; i++) {
			settle(level, random, top, i);
		}
		return true;
	}

	private static BlockPos floor(WorldGenLevel level, int x, int z) {
		return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
	}

	private static boolean isEarth(WorldGenLevel level, BlockPos floor) {
		return level.getFluidState(floor.below()).isEmpty() && level.getBlockState(floor.below()).is(EncoreContent.MOUNDS_STAND_ON);
	}

	/** Down to firm ground too, so that nothing floats on a slope. */
	private static void column(WorldGenLevel level, BlockPos foot, int height, BlockState earth) {
		for (BlockPos below = foot.below(); foot.getY() - below.getY() <= SLOPE && level.getBlockState(below).canBeReplaced(); below = below.below()) {
			level.setBlock(below, earth, Block.UPDATE_CLIENTS);
		}
		for (int y = 0; y < height; y++) {
			level.setBlock(foot.above(y), earth, Block.UPDATE_CLIENTS);
		}
	}

	/** Two blocks long, lying about, each on another side. */
	private static void log(WorldGenLevel level, RandomSource random, BlockPos middle, int number) {
		Direction side = Direction.from2DDataValue(number);
		Direction along = random.nextBoolean() ? side : side.getClockWise();
		BlockPos start = middle.relative(side, 3 + random.nextInt(2)).relative(side.getClockWise(), random.nextInt(3) - 1);
		BlockState wood = EncoreContent.DEAD_LOG.defaultBlockState().setValue(DeadLogBlock.WILD, true).setValue(RotatedPillarBlock.AXIS, along.getAxis());
		for (int i = 0; i < 2; i++) {
			BlockPos spot = start.relative(along, i);
			BlockPos floor = floor(level, spot.getX(), spot.getZ());
			if (isEarth(level, floor) && level.getBlockState(floor).canBeReplaced() && !level.getBlockState(floor).is(BlockTags.LEAVES)) {
				level.setBlock(floor, wood, Block.UPDATE_CLIENTS);
			}
		}
	}

	private static void settle(WorldGenLevel level, RandomSource random, BlockPos mound, int number) {
		Termite termite = EncoreContent.TERMITE.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
		if (termite == null) {
			return;
		}
		Direction side = Direction.from2DDataValue(number);
		BlockPos pos = floor(level, mound.getX() + 2 * side.getStepX(), mound.getZ() + 2 * side.getStepZ());
		termite.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
		termite.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
		termite.settleAt(mound);
		level.addFreshEntityWithPassengers(termite);
	}
}
