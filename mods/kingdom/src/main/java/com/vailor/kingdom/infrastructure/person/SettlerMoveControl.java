package com.vailor.kingdom.infrastructure.person;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** Walks as other creatures do, and climbs when the way goes straight up or down a ladder. */
final class SettlerMoveControl extends MoveControl<Settler> {
	private static final double CLIMB = 0.18;
	private static final double DESCEND = -0.14;

	SettlerMoveControl(Settler settler) {
		super(settler);
	}

	@Override
	public void tick() {
		if (!climbs()) {
			super.tick();
		}
	}

	private boolean climbs() {
		Path way = mob.getNavigation().getPath();
		if (way == null || way.isDone()) {
			return false;
		}
		BlockPos next = way.getNextNodePos();
		double dx = next.getX() + 0.5 - mob.getX(), dy = next.getY() - mob.getY(), dz = next.getZ() + 0.5 - mob.getZ();
		boolean straight = Math.abs(dx) < 0.7 && Math.abs(dz) < 0.7;
		boolean ladder = isLadder(next) || isLadder(next.below()) || isLadder(mob.blockPosition());
		if (!straight || !ladder || Math.abs(dy) < 0.05 || dy < 0 && mob.onGround() && !isLadder(mob.blockPosition().below())) {
			return false;
		}
		operation = Operation.WAIT;
		mob.setSpeed(0);
		mob.setZza(0);
		mob.setDeltaMovement(new Vec3(dx * 0.2, dy > 0 ? CLIMB : DESCEND, dz * 0.2));
		mob.resetFallDistance();
		return true;
	}

	private boolean isLadder(BlockPos pos) {
		return mob.level().getBlockState(pos).is(BlockTags.CLIMBABLE);
	}
}
