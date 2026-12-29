package com.vailor.kingdom.infrastructure.person;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.Vec3;

/** Goes up or down a tower step by step, hand over hand on ladders. */
final class Climb {
	private static final double REACH = 0.3;
	private static final double SPEED = 0.16;
	private static final int GIVES_UP_AFTER = 100;

	private final Settler who;
	private final List<BlockPos> way;
	private int next;
	private int stuck;

	/** @param way every step, the first being where to begin. Someone part of the way along goes on from there. */
	Climb(Settler who, List<BlockPos> way) {
		this.who = who;
		this.way = way;
		double nearest = Double.MAX_VALUE;
		for (int i = 0; i < way.size(); i++) {
			double distance = Vec3.atBottomCenterOf(way.get(i)).distanceToSqr(who.position());
			if (distance <= nearest) {
				nearest = distance;
				next = i;
			}
		}
	}

	Walk.Progress tick() {
		who.getNavigation().stop();
		if (next >= way.size()) {
			return Walk.Progress.THERE;
		}
		BlockPos step = way.get(next);
		double dx = step.getX() + 0.5 - who.getX(), dy = step.getY() - who.getY(), dz = step.getZ() + 0.5 - who.getZ();
		double flat = Math.hypot(dx, dz);
		if (flat < REACH && Math.abs(dy) < 0.3) {
			next++;
			stuck = 0;
			return next >= way.size() ? Walk.Progress.THERE : Walk.Progress.WALKING;
		}
		if (++stuck > GIVES_UP_AFTER) {
			return Walk.Progress.STUCK;
		}
		if (isLadder(step) || isLadder(who.blockPosition())) {
			double pull = Math.min(1, 0.12 / Math.max(flat, 1.0E-4));
			// Even a hair too low is too low: the edge of the floor would hold them back.
			double rise = dy > 0.001 ? Math.min(SPEED, dy + 0.05) : dy < -0.05 ? Math.max(-SPEED, dy) : 0;
			who.setDeltaMovement(dx * pull, rise, dz * pull);
			who.resetFallDistance();
			who.getLookControl().setLookAt(step.getX() + 0.5, who.getEyeY() + Math.signum(dy), step.getZ() + 0.5);
		} else {
			who.getMoveControl().setWantedPosition(step.getX() + 0.5, step.getY(), step.getZ() + 0.5, Errand.STROLL);
		}
		return Walk.Progress.WALKING;
	}

	/** On a ladder or at its top. */
	private boolean isLadder(BlockPos pos) {
		BlockState here = who.level().getBlockState(pos), below = who.level().getBlockState(pos.below());
		return here.is(BlockTags.CLIMBABLE) || below.is(BlockTags.CLIMBABLE);
	}
}
