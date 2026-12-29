package com.vailor.dread.infrastructure;

import com.vailor.dread.DreadMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The front door of a house: roofed on one side, open to the sky on the other.
 *
 * @param pos     its lower half
 * @param outward the way out
 */
record Door(BlockPos pos, Direction outward) {
	/** Whatever keeps a door shut for good, as the door itself or next to it. */
	static final TagKey<Block> BARS_DOORS = TagKey.create(Registries.BLOCK, DreadMod.id("bars_doors"));
	/** A porch no deeper than this is still outside. */
	private static final int PORCH = 3;
	private static final int ROOM = 2;
	private static final double WHOLE_DOOR = 1.6;

	static @Nullable Door at(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof DoorBlock) || state.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) {
			return null;
		}
		Direction facing = state.getValue(DoorBlock.FACING);
		if (leadsOut(level, pos, facing)) {
			return new Door(pos.immutable(), facing);
		}
		return leadsOut(level, pos, facing.getOpposite()) ? new Door(pos.immutable(), facing.getOpposite()) : null;
	}

	private static boolean leadsOut(Level level, BlockPos door, Direction way) {
		for (int in = 1; in <= ROOM; in++) {
			if (!isRoofed(level, door.relative(way, -in))) {
				return false;
			}
		}
		for (int out = 1; out <= PORCH; out++) {
			if (!isRoofed(level, door.relative(way, out))) {
				return true;
			}
		}
		return false;
	}

	/** Never loads anything: where no chunk is, there is no roof. */
	static boolean isRoofed(Level level, BlockPos pos) {
		return level.isLoaded(pos) && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) > pos.getY() + 1;
	}

	boolean isThere(Level level) {
		return level.getBlockState(pos).getBlock() instanceof DoorBlock;
	}

	boolean isShut(Level level) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof DoorBlock && !state.getValue(DoorBlock.OPEN);
	}

	boolean isBarred(Level level) {
		for (BlockPos half : new BlockPos[] {pos, pos.above()}) {
			if (level.getBlockState(half).is(BARS_DOORS)) {
				return true;
			}
			for (Direction side : Direction.values()) {
				if (level.getBlockState(half.relative(side)).is(BARS_DOORS)) {
					return true;
				}
			}
		}
		return false;
	}

	/** How far out of the house a point is, in blocks from the middle of the door. Negative is inside. */
	double outside(Vec3 point) {
		Vec3 from = point.subtract(Vec3.atBottomCenterOf(pos));
		return from.x * outward.getStepX() + from.z * outward.getStepZ();
	}

	/** Its other leaf counts as well. */
	boolean isAt(Vec3 point) {
		return point.closerThan(middle(), WHOLE_DOOR);
	}

	Vec3 middle() {
		return Vec3.atBottomCenterOf(pos).add(0, 1, 0);
	}
}
