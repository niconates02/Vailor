package com.vailor.wilds.infrastructure.kit;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/** Looks at the blocks around something, nearest first. */
public final class Nearby {
	private Nearby() {
	}

	/** Reads up to (2 range + 1) squared times (2 height + 1) blocks, so call it rarely. */
	public static @Nullable BlockPos closest(BlockPos from, int range, int height, Predicate<BlockPos> wanted) {
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(from, range, height, range)) {
			if (wanted.test(pos)) {
				return pos.immutable();
			}
		}
		return null;
	}
}
