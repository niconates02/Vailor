package com.vailor.core.game;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Where a creature can stand, and where it is safe to put one down. */
public final class Footing {
	private static final double A_CARPET = 0.13;
	/** As much of the floor as one can stand on safely. */
	private static final double A_FLOOR = 0.85;
	private static final int BESIDE_LAVA = 2;
	private static final int ROUND = 3;

	private Footing() {
	}

	/** Where its feet would be if a creature stood in a block, or null if it cannot. Says nothing of water, nor of how tall it is. */
	public static @Nullable Vec3 feet(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return null;
		}
		BlockState here = level.getBlockState(pos), under = level.getBlockState(pos.below());
		VoxelShape shape = here.getCollisionShape(level, pos), floor = under.getCollisionShape(level, pos.below());
		if (here.is(BlockTags.FIRE) || !shape.isEmpty() && shape.max(Direction.Axis.Y) > A_CARPET) {
			return null;
		}
		if (floor.isEmpty() || floor.max(Direction.Axis.Y) > 1 || under.getBlock() instanceof EntityBlock || under.is(BlockTags.CAMPFIRES)) {
			return null;
		}
		double height = shape.isEmpty() ? floor.max(Direction.Axis.Y) - 1 : shape.max(Direction.Axis.Y);
		return new Vec3(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5);
	}

	/** Nothing about that burns. */
	public static boolean isSafe(ServerLevel level, BlockPos pos) {
		if (level.getBlockState(pos.below()).is(Blocks.MAGMA_BLOCK)) {
			return false;
		}
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-BESIDE_LAVA, -1, -BESIDE_LAVA), pos.offset(BESIDE_LAVA, 1, BESIDE_LAVA))) {
			if (!level.isLoaded(near) || level.getFluidState(near).is(FluidTags.LAVA)) {
				return false;
			}
		}
		return true;
	}

	/** Safe ground in sight of somebody, the nearest first, and their own place only if there is no other. Loads the land it looks at. */
	static List<Vec3> near(ServerPlayer by, EntityType<?> type, int enough) {
		ServerLevel level = by.level();
		BlockPos at = by.blockPosition();
		int reach = ROUND + BESIDE_LAVA;
		for (int x = SectionPos.blockToSectionCoord(at.getX() - reach); x <= SectionPos.blockToSectionCoord(at.getX() + reach); x++) {
			for (int z = SectionPos.blockToSectionCoord(at.getZ() - reach); z <= SectionPos.blockToSectionCoord(at.getZ() + reach); z++) {
				level.getChunk(x, z);
			}
		}
		var found = new ArrayList<Vec3>();
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(at, ROUND, ROUND, ROUND)) {
			Vec3 feet = pos.equals(at) ? null : landing(level, pos, type, by);
			if (feet != null) {
				found.add(feet);
				if (found.size() == enough) {
					return found;
				}
			}
		}
		Vec3 feet = found.isEmpty() ? landing(level, at, type, by) : null;
		return feet == null ? found : List.of(feet);
	}

	private static @Nullable Vec3 landing(ServerLevel level, BlockPos pos, EntityType<?> type, ServerPlayer by) {
		BlockState here = level.getBlockState(pos);
		if (!here.getFluidState().isEmpty() || here.is(Blocks.NETHER_PORTAL) || here.is(Blocks.SWEET_BERRY_BUSH) || here.is(Blocks.WITHER_ROSE) || here.is(Blocks.POWDER_SNOW)
				|| !level.getWorldBorder().isWithinBounds(pos)) {
			return null;
		}
		Vec3 feet = feet(level, pos);
		VoxelShape floor = level.getBlockState(pos.below()).getCollisionShape(level, pos.below());
		if (feet == null || floor.bounds().getXsize() < A_FLOOR || floor.bounds().getZsize() < A_FLOOR || !isSafe(level, pos)
				|| !level.noCollision(type.getSpawnAABB(feet.x, feet.y, feet.z))) {
			return null;
		}
		// Not behind a wall either.
		return level.clip(new ClipContext(by.getEyePosition(), feet.add(0, 0.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by)).getType() == HitResult.Type.MISS ? feet : null;
	}
}
