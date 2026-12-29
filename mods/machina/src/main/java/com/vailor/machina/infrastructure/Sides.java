package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Axis;
import com.vailor.machina.domain.drive.Side;
import com.vailor.machina.domain.drive.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Converts between the game's directions and places and the drivetrain's own. */
public final class Sides {
	private Sides() {
	}

	public static Side of(Direction direction) {
		return switch (direction) {
			case DOWN -> Side.DOWN;
			case UP -> Side.UP;
			case NORTH -> Side.NORTH;
			case SOUTH -> Side.SOUTH;
			case WEST -> Side.WEST;
			case EAST -> Side.EAST;
		};
	}

	public static Axis of(Direction.Axis axis) {
		return switch (axis) {
			case X -> Axis.X;
			case Y -> Axis.Y;
			case Z -> Axis.Z;
		};
	}

	public static Spot of(BlockPos pos) {
		return new Spot(pos.getX(), pos.getY(), pos.getZ());
	}
}
