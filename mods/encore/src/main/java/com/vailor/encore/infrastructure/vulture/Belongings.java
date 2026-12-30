package com.vailor.encore.infrastructure.vulture;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a player dropped when they died. Items vanish after five minutes in a loaded place, and their
 * age stands still while nobody is near, so for as long as one is left there is something to find.
 */
final class Belongings {
	private static final double SCATTERED = 3;
	/** Five minutes. Only for items that something else keeps from vanishing. */
	private static final int LONGEST = 6000;
	private final Map<UUID, Vec3> pieces = new HashMap<>();

	/** Call at the moment of death, when the things are still in the air. */
	Belongings(ServerLevel level, Vec3 at) {
		for (ItemEntity piece : level.getEntitiesOfClass(ItemEntity.class, net.minecraft.world.phys.AABB.ofSize(at, SCATTERED, 2 * SCATTERED, SCATTERED),
				piece -> piece.tickCount == 0 && piece.isAlive())) {
			pieces.put(piece.getUUID(), piece.position());
		}
	}

	/** Where one of them lies, or null when all are gone. */
	@Nullable Vec3 where(ServerLevel level) {
		pieces.entrySet().removeIf(entry -> {
			if (level.getEntity(entry.getKey()) instanceof ItemEntity piece && piece.isAlive()) {
				entry.setValue(piece.position());
				return piece.getAge() >= LONGEST;
			}
			// In the tick in which the land is unloaded its things are out of sight already, but still count as loaded.
			ChunkPos there = ChunkPos.containing(BlockPos.containing(entry.getValue()));
			return level.hasChunk(there.x(), there.z()) && level.areEntitiesLoaded(there.pack());
		});
		return pieces.isEmpty() ? null : pieces.values().iterator().next();
	}

	boolean contains(ItemEntity item) {
		return pieces.containsKey(item.getUUID());
	}
}
