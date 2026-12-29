package com.vailor.kingdom.infrastructure.realm;

import com.vailor.kingdom.infrastructure.Spots;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.Heightmap;

/** Finds places where a person can stand. Only in chunks that are loaded. */
public final class Places {
	private static final int TRIES = 32;

	private Places() {
	}

	public static boolean canStand(ServerLevel level, BlockPos feet) {
		return Spots.isLoaded(level, feet) && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
				&& isClear(level, feet) && isClear(level, feet.above());
	}

	private static boolean isClear(ServerLevel level, BlockPos pos) {
		var state = level.getBlockState(pos);
		return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty() && !state.is(BlockTags.FIRE);
	}

	/** Beside something, such as a chest or a bed, on nearly the same level. */
	public static Optional<BlockPos> standingNear(ServerLevel level, BlockPos pos) {
		for (BlockPos spot : BlockPos.withinBoxByManhattanDistance(pos, 2, 1, 2)) {
			if (!spot.equals(pos) && canStand(level, spot)) {
				return Optional.of(spot.immutable());
			}
		}
		return Optional.empty();
	}

	/** Out of blocks that were put where someone stood, to the nearest place with room. Sideways rather than up, or they would end on the roof. */
	public static Optional<BlockPos> wayOut(ServerLevel level, BlockPos from) {
		return BlockPos.betweenClosedStream(from.offset(-5, -3, -5), from.offset(5, 5, 5)).filter(spot -> canStand(level, spot)).map(BlockPos::immutable)
				.min(Comparator.comparingDouble(spot -> Math.hypot(spot.getX() - from.getX(), spot.getZ() - from.getZ()) + 3 * Math.abs(spot.getY() - from.getY())));
	}

	/** Open ground some way from a town's middle. Not a roof: whoever starts there cannot get down. */
	static Optional<BlockPos> outskirts(ServerLevel level, BlockPos middle, Predicate<BlockPos> isBuilding) {
		for (int i = 0; i < TRIES; i++) {
			double angle = level.getRandom().nextDouble() * Math.PI * 2, far = 24 + level.getRandom().nextInt(9);
			BlockPos column = middle.offset((int) (Math.cos(angle) * far), 0, (int) (Math.sin(angle) * far));
			if (!level.isPositionEntityTicking(column)) {
				continue;
			}
			BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
			if (Math.abs(ground.getY() - middle.getY()) <= 12 && canStand(level, ground) && !isBuilding.test(ground.below())) {
				return Optional.of(ground);
			}
		}
		return Optional.empty();
	}
}
