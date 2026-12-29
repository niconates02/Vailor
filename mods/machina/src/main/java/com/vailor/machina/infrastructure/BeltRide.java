package com.vailor.machina.infrastructure;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Moves whoever stands on a belt along with it. This is added to their own walking and never touches
 * their speed, so walking on a belt feels like walking. Sneaking stands firm. Each side of the game
 * moves only those it is in charge of: the player's own game moves the player.
 */
final class BeltRide {
	/** High enough for the steps of a sloped belt, too low for anything else. */
	private static final double STEP = 0.2;
	private static final double LEAST = 1e-6;

	private BeltRide() {
	}

	/** @param step blocks this tick, below 0 against {@code facing} */
	static void carry(Level level, BlockPos belt, Direction facing, double step) {
		AABB over = new AABB(belt).move(0, 0.5, 0).expandTowards(0, 0.5, 0).inflate(0.5, 0, 0.5);
		for (Entity entity : level.getEntities((Entity) null, over, BeltRide::rides)) {
			// Each stands on one block, however many it reaches over.
			if (entity.getOnPos().equals(belt)) {
				carry(entity, new Vec3(facing.getStepX() * step, 0, facing.getStepZ() * step));
			}
		}
	}

	private static boolean rides(Entity entity) {
		return entity.isLocalInstanceAuthoritative() && entity.onGround() && !entity.isShiftKeyDown() && !entity.isPassenger()
				&& !entity.noPhysics && !entity.isSpectator() && entity.getPistonPushReaction() != PushReaction.IGNORE_ENTITY
				&& !(entity instanceof ItemEntity || entity instanceof ExperienceOrb);
	}

	private static void carry(Entity entity, Vec3 along) {
		AABB from = entity.getBoundingBox();
		Vec3 moved = slide(entity, from, along);
		if (moved.distanceToSqr(along) > LEAST * LEAST) {
			Vec3 up = slide(entity, from, new Vec3(0, STEP, 0));
			Vec3 over = slide(entity, from.move(up), along);
			if (over.lengthSqr() > moved.lengthSqr() + LEAST * LEAST) {
				moved = up.add(over);
			}
		}
		// Down to the belt again, unless that is no step but a drop.
		Vec3 down = slide(entity, from.move(moved), new Vec3(0, -2 * STEP, 0));
		if (down.y > -2 * STEP + LEAST) {
			moved = moved.add(down);
		}
		if (moved.lengthSqr() > LEAST * LEAST) {
			entity.setPos(entity.position().add(moved));
		}
	}

	private static Vec3 slide(Entity entity, AABB box, Vec3 by) {
		return Entity.collideBoundingBox(entity, by, box, entity.level(), List.of());
	}
}
