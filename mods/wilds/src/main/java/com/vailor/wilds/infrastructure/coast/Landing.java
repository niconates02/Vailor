package com.vailor.wilds.infrastructure.coast;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** The way down: over whatever lies between, then in from above. */
final class Landing {
	private static final double NEAR = 2.5;
	private static final double OVER_IT = 2.5;
	private final CoastBird bird;

	Landing(CoastBird bird) {
		this.bird = bird;
	}

	/** One tick of the way. Whether it stands there now. */
	boolean flyTo(BlockPos ground) {
		Vec3 seat = Vec3.atBottomCenterOf(ground.above());
		double off = Math.hypot(seat.x - bird.getX(), seat.z - bird.getZ());
		if (bird.stands() && off < NEAR + 1) {
			return true;
		}
		bird.getNavigation().stop();
		double height = seat.y - 0.4;
		if (off > NEAR) {
			// From far off it comes down in one long line.
			height = Math.max(seat.y + Math.min(8, 1 + off * 0.35), Shore.top(bird, bird.getX(), bird.getZ()) + (off > 2 * NEAR ? OVER_IT : 0.5));
			height = Math.min(height, Math.max(bird.getY(), seat.y + OVER_IT) + 1);
		}
		if (bird.horizontalCollision) {
			height = bird.getY() + 2;
		}
		bird.getMoveControl().setWantedPosition(seat.x, height, seat.z, off > NEAR ? 1 : 0.7);
		return false;
	}
}
