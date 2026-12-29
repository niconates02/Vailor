package com.vailor.household.infrastructure.elf;

import com.vailor.core.game.Footing;
import com.vailor.household.domain.chore.Place;
import com.vailor.household.infrastructure.Spots;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Where an elf can stand. It needs only one block of height. */
public final class Standing {
	private static final double A_CARPET = 0.13;
	private static final int DOWN = 2;

	private Standing() {
	}

	/** Where its feet would be if it stood in a block, or null if it cannot. */
	public static @Nullable Vec3 feet(ServerLevel level, BlockPos pos) {
		return !level.isLoaded(pos) || isDeep(level, pos, level.getBlockState(pos)) ? null : Footing.feet(level, pos);
	}

	/** Rice stands in water that one can stand in as well. */
	private static boolean isDeep(ServerLevel level, BlockPos pos, BlockState here) {
		return !here.getFluidState().isEmpty() && (!here.getFluidState().is(FluidTags.WATER) || !level.getFluidState(pos.above()).isEmpty());
	}

	/**
	 * Where to stand to use a block, nearest first. Only on the side it was shown from, and where one can go
	 * around the block from there: what lies behind a wall was not shown.
	 */
	static List<BlockPos> beside(ServerLevel level, Place place, BlockPos from) {
		BlockPos target = Spots.pos(place);
		var found = new ArrayList<BlockPos>();
		if (isOpen(level, target) && feet(level, target) != null) {
			// A plant is tended standing in it.
			found.add(target);
		}
		Direction shown = Spots.face(place);
		BlockPos before = target.relative(shown);
		if (isOpen(level, before)) {
			addColumn(level, before, found);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos around = target.relative(side);
				if (side.getAxis() != shown.getAxis() && isOpen(level, around) && isOpen(level, before.relative(side))) {
					addColumn(level, around, found);
				}
			}
		}
		found.sort(Comparator.comparingDouble(pos -> pos.distSqr(from)));
		return found;
	}

	/** The first floor at or a little below a place. */
	private static void addColumn(ServerLevel level, BlockPos top, List<BlockPos> found) {
		BlockPos pos = top;
		for (int i = 0; i <= DOWN && isOpen(level, pos); i++, pos = pos.below()) {
			if (feet(level, pos) != null) {
				if (!found.contains(pos)) {
					found.add(pos);
				}
				return;
			}
		}
	}

	private static boolean isOpen(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return false;
		}
		VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
		return shape.isEmpty() || shape.max(Direction.Axis.Y) <= A_CARPET;
	}
}
