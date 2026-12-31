package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.infrastructure.kit.Flight;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Reading the line between land and sea. */
final class Shore {
	private static final int DEEPEST = 40;
	private static final int LOOKS_FROM = 4;
	private static final int TRIES = 18;
	/** So many of them only accept a place beside the water. */
	private static final int TRIES_FOR_WATERSIDE = 13;

	private Shore() {
	}

	static boolean isWater(LevelReader level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	static boolean isKelp(BlockState state) {
		return state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT);
	}

	/** Something to stand on, out of the water, with room above it. */
	static boolean isDry(LevelReader level, BlockPos ground) {
		return level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
				&& level.isEmptyBlock(ground.above()) && level.isEmptyBlock(ground.above(2));
	}

	/** Where the water around it ends above, or not a number if it is not in water. */
	static double surface(Entity animal) {
		LevelReader level = animal.level();
		BlockPos.MutableBlockPos at = animal.blockPosition().mutable();
		double surface = Double.NaN;
		for (int i = 0; i < DEEPEST && isWater(level, at); i++, at.move(Direction.UP)) {
			surface = at.getY() + level.getFluidState(at).getHeight(level, at);
		}
		return surface;
	}

	/** The height of the ground or the water there, as the bird sees it: not of a roof or a cliff that hangs over both. */
	static int top(WildAnimal bird, double x, double z) {
		LevelReader level = bird.level();
		BlockPos.MutableBlockPos pos = BlockPos.containing(x, bird.getY() + LOOKS_FROM, z).mutable();
		int highest = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
		if (highest <= pos.getY() || !level.isEmptyBlock(pos)) {
			return highest;
		}
		for (int i = 0; i < DEEPEST && level.isEmptyBlock(pos); i++) {
			pos.move(Direction.DOWN);
		}
		return pos.getY() + 1;
	}

	static boolean isUnderTheSky(WildAnimal bird) {
		return bird.level().getHeight(Heightmap.Types.MOTION_BLOCKING, bird.getBlockX(), bird.getBlockZ()) <= bird.getY() + 1;
	}

	/** Dry ground to come down on, beside the water if there is any, never higher than the bird is now. */
	static @Nullable BlockPos landing(WildAnimal bird, int range) {
		RandomSource random = bird.getRandom();
		LevelReader level = bird.level();
		for (int i = 0; i < TRIES; i++) {
			BlockPos ground = topAt(bird, random.nextIntBetweenInclusive(-range, range), random.nextIntBetweenInclusive(-range, range));
			if (ground != null && ground.getY() < bird.getY() + 2 && bird.isWithinHome(ground) && isDry(level, ground)
					&& (i >= TRIES_FOR_WATERSIDE || Spawning.isBank(level, ground, 7)) && isClear(bird, ground)) {
				return ground;
			}
		}
		BlockPos below = topAt(bird, 0, 0);
		return below != null && isDry(level, below) ? below : null;
	}

	private static boolean isClear(WildAnimal bird, BlockPos ground) {
		return bird.level().clip(new ClipContext(bird.getEyePosition(), Vec3.atBottomCenterOf(ground.above()).add(0, 0.5, 0),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bird)).getType() == HitResult.Type.MISS;
	}

	/** High enough above everything that it has to fly down. */
	static boolean isAloft(WildAnimal bird) {
		return Flight.isAloft(bird) && bird.level().noCollision(bird, bird.getBoundingBox().move(0, -1.2, 0));
	}

	/** The surface of open water near by. */
	static @Nullable BlockPos openWater(WildAnimal bird, int nearest, int farthest) {
		RandomSource random = bird.getRandom();
		for (int i = 0; i < TRIES; i++) {
			double angle = random.nextDouble() * 2 * Math.PI;
			double far = nearest + random.nextDouble() * (farthest - nearest);
			BlockPos surface = topAt(bird, (int) (Math.cos(angle) * far), (int) (Math.sin(angle) * far));
			if (surface != null && isWater(bird.level(), surface) && isWater(bird.level(), surface.north(3)) && isWater(bird.level(), surface.south(3))
					&& isWater(bird.level(), surface.east(3)) && isWater(bird.level(), surface.west(3))) {
				return surface;
			}
		}
		return null;
	}

	private static @Nullable BlockPos topAt(WildAnimal bird, int dx, int dz) {
		BlockPos pos = bird.blockPosition().offset(dx, 0, dz);
		return bird.level().hasChunkAt(pos) ? new BlockPos(pos.getX(), top(bird, pos.getX(), pos.getZ()) - 1, pos.getZ()) : null;
	}
}
