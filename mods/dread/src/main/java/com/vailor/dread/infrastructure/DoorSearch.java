package com.vailor.dread.infrastructure;

import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Looks for the front door nearest to a place, one thin slice of the surroundings at a time. */
final class DoorSearch {
	private static final int ACROSS = 10;
	private static final int UP_AND_DOWN = 3;

	private final Level level;
	private final BlockPos centre;
	private int slice = -ACROSS;
	private @Nullable Door nearest;

	DoorSearch(Level level, BlockPos centre) {
		this.level = level;
		this.centre = centre;
	}

	boolean isOver() {
		return slice > ACROSS;
	}

	/** The nearest found so far. A barred door is no door. */
	@Nullable Door nearest() {
		return nearest;
	}

	/** Some 150 blocks. Call once a tick. */
	void step() {
		if (isOver()) {
			return;
		}
		var closer = Comparator.<Door>comparingDouble(door -> door.pos().distSqr(centre));
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(slice, -UP_AND_DOWN, -ACROSS), centre.offset(slice, UP_AND_DOWN, ACROSS))) {
			Door door = level.isLoaded(pos) ? Door.at(level, pos) : null;
			if (door != null && !door.isBarred(level) && (nearest == null || closer.compare(door, nearest) < 0)) {
				nearest = door;
			}
		}
		slice++;
	}

	DoorSearch finish() {
		while (!isOver()) {
			step();
		}
		return this;
	}
}
