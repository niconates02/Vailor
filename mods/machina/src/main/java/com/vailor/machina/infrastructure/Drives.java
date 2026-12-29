package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Drivetrain;
import com.vailor.machina.domain.drive.Spot;
import com.vailor.machina.domain.drive.Train;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Keeps one drivetrain for each world, made only of the blocks that are loaded. A part joins when
 * its chunk loads and leaves when it unloads or is broken, so nothing here ever loads a chunk and
 * nothing about trains needs saving. The game keeps chunks a little out of reach in memory; parts
 * there stay in their train, but engines, cranks and machines rest until they are back. All on the server thread.
 */
public final class Drives {
	private static final Map<ServerLevel, Drives> WORLDS = new IdentityHashMap<>();
	private final Drivetrain drivetrain = new Drivetrain();
	private final Map<Spot, DrivePart> present = new HashMap<>();
	/** Newcomers may take the place of an equal part, which changes no train, but still have to be told. */
	private final Set<Spot> arrived = new HashSet<>();

	private Drives() {
	}

	static void register() {
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof DrivePart part) {
				Drives world = WORLDS.computeIfAbsent(level, l -> new Drives());
				Spot spot = Sides.of(entity.getBlockPos());
				world.present.put(spot, part);
				world.arrived.add(spot);
				world.drivetrain.put(spot, part.part());
			}
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
			Drives world = WORLDS.get(level);
			Spot spot = Sides.of(entity.getBlockPos());
			// A replaced block entity may leave after its successor has arrived.
			if (world != null && entity instanceof DrivePart part && world.present.remove(spot, part)) {
				world.drivetrain.remove(spot);
			}
		});
		ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.register((level, chunk, before, after) -> {
			if (before.isOrAfter(FullChunkStatus.BLOCK_TICKING) && !after.isOrAfter(FullChunkStatus.BLOCK_TICKING)) {
				for (BlockEntity entity : chunk.getBlockEntities().values()) {
					if (entity instanceof DrivePart part) {
						part.rest();
						changed(entity, part);
					}
				}
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			Drives world = WORLDS.get(level);
			if (world != null) {
				world.settle(level.getGameTime());
			}
		});
		ServerLevelEvents.UNLOAD.register((server, level) -> WORLDS.remove(level));
	}

	/** Call when a part may have changed what it is. Cheap if it did not. */
	static <T extends BlockEntity & DrivePart> void changed(T entity) {
		changed(entity, entity);
	}

	private static void changed(BlockEntity entity, DrivePart part) {
		if (entity.getLevel() instanceof ServerLevel level) {
			Drives world = WORLDS.get(level);
			Spot spot = Sides.of(entity.getBlockPos());
			if (world != null && world.present.get(spot) == part) {
				world.drivetrain.put(spot, part.part());
			}
		}
	}

	private void settle(long now) {
		for (Train train : drivetrain.settle(now)) {
			for (Spot spot : train.members()) {
				present.get(spot).turning().joined(train);
			}
		}
		for (Spot spot : arrived) {
			DrivePart part = present.get(spot);
			Train train = drivetrain.train(spot);
			if (part != null && train != null) {
				part.turning().joined(train);
			}
		}
		arrived.clear();
	}
}
