package com.vailor.machina.infrastructure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Puts the blocks of mill arms back into the world. This is the one place that does so. A block stays away only as long as a hub
 * says that it turns it, so it does not matter how the hub went: used, broken, blown up, replaced by a
 * command, or saved a moment earlier or later than the arm before a crash. It all happens on the server thread.
 */
final class MillArms {
	private static final int TICKS_BETWEEN_LOOKS = 20;
	/** Higher than any arm, so whoever is caught in one comes out on top. */
	private static final int HIGHEST_LIFT = 32;
	private static final Map<ServerLevel, MillArms> WORLDS = new IdentityHashMap<>();

	private final Set<MillArmBlockEntity> away = Collections.newSetFromMap(new IdentityHashMap<>());
	/** Those that left the world this tick, with a chunk or because something took their place. */
	private final List<MillArmBlockEntity> gone = new ArrayList<>();
	private boolean due = true;

	private MillArms() {
	}

	static void register() {
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof MillArmBlockEntity arm) {
				in(level).away.add(arm);
			}
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
			MillArms arms = WORLDS.get(level);
			if (arms != null && entity instanceof MillArmBlockEntity arm) {
				arms.away.remove(arm);
				arms.gone.add(arm);
			} else if (arms != null && entity instanceof MillHubBlockEntity) {
				arms.due = true;
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			MillArms arms = WORLDS.get(level);
			if (arms != null && (arms.due || !arms.gone.isEmpty() || level.getGameTime() % TICKS_BETWEEN_LOOKS == 0)) {
				arms.settle(level);
			}
		});
		ServerLevelEvents.UNLOAD.register((server, level) -> WORLDS.remove(level));
	}

	private static MillArms in(ServerLevel level) {
		return WORLDS.computeIfAbsent(level, l -> new MillArms());
	}

	/** Puts back every block that no hub turns any more, now. */
	static void settleNow(ServerLevel level) {
		in(level).settle(level);
	}

	/** The same at the end of this tick, when whatever happened to the hub is over. */
	static void settleSoon(ServerLevel level) {
		in(level).due = true;
	}

	private void settle(ServerLevel level) {
		due = false;
		List<MillArmBlockEntity> left = List.copyOf(gone);
		gone.clear();
		for (MillArmBlockEntity arm : left) {
			BlockPos pos = arm.getBlockPos();
			// If its chunk was unloaded the block is safe in there.
			if (level.isLoaded(pos) && !level.getBlockState(pos).is(MachinaContent.MILL_ARM)) {
				Block.dropResources(arm.handOver(), level, pos);
			}
		}
		List<MillArmBlockEntity> free = away.stream().filter(arm -> isFree(level, arm)).toList();
		for (MillArmBlockEntity arm : free) {
			// Quietly, all of them before anybody else looks: a neighbour that is not back yet must not make it fall off.
			level.setBlock(arm.getBlockPos(), arm.handOver(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		free.forEach(arm -> freeWhoeverStandsIn(level, arm.getBlockPos()));
	}

	/** False while its hub is out of sight, for then nobody knows. */
	private static boolean isFree(ServerLevel level, MillArmBlockEntity arm) {
		BlockPos hubAt = arm.hub();
		return level.isLoaded(arm.getBlockPos()) && level.isLoaded(hubAt)
				&& !(level.getBlockEntity(hubAt) instanceof MillHubBlockEntity hub && hub.turns(arm.getBlockPos(), arm.carried()));
	}

	private static void freeWhoeverStandsIn(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getCollisionShape(level, pos).isEmpty()) {
			return;
		}
		for (LivingEntity caught : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), e -> !e.isPassenger() && !e.isSpectator() && !e.noPhysics)) {
			AABB box = caught.getBoundingBox().deflate(1.0E-4);
			for (double up = 0; up <= HIGHEST_LIFT; up += 0.5) {
				if (level.noCollision(caught, box.move(0, up, 0))) {
					if (up > 0) {
						caught.teleportTo(caught.getX(), caught.getY() + up, caught.getZ());
						caught.resetFallDistance();
					}
					break;
				}
			}
		}
	}
}
