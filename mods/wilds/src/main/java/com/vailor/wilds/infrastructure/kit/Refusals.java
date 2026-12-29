package com.vailor.wilds.infrastructure.kit;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/**
 * Asks about {@link Ground} once, when an animal is about to take or change something, and remembers a
 * refusal for a while. So a search costs nobody anything, and the animal does not stand before the same
 * guarded thing for ever.
 */
public final class Refusals {
	private static final int REMEMBERS_FOR = 1200;
	private static final int MOST = 64;
	private final Map<BlockPos, Long> until = new HashMap<>();

	public boolean knows(Entity animal, BlockPos pos) {
		Long end = until.get(pos);
		return end != null && animal.level().getGameTime() < end;
	}

	/** See {@link Ground#mayChange}. */
	public boolean mayChange(Entity animal, BlockPos pos) {
		return !knows(animal, pos) && (Ground.mayChange(animal, pos) || remember(animal, pos));
	}

	/** See {@link Ground#isOpenTo}. */
	public boolean isOpenTo(Entity animal, BlockPos pos) {
		return !knows(animal, pos) && (Ground.isOpenTo(animal, pos) || remember(animal, pos));
	}

	/** Always false, the answer it got. */
	public boolean remember(Entity animal, BlockPos pos) {
		long now = animal.level().getGameTime();
		if (until.size() >= MOST) {
			until.values().removeIf(end -> end <= now);
		}
		until.put(pos.immutable(), now + REMEMBERS_FOR);
		return false;
	}
}
