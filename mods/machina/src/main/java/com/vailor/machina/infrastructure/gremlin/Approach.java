package com.vailor.machina.infrastructure.gremlin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** One walk to a block. It is given up where no way leads there. */
final class Approach {
	private static final double ARM = 2.2;
	private static final double ARM_UP = 2.6;
	private static final double ARM_DOWN = 1.6;
	private static final int PATH_EVERY = 20;
	private static final int GIVES_UP_AFTER = 500;

	private final Gremlin gremlin;
	private final BlockPos pos;
	private final double pace;
	private int walked;

	Approach(Gremlin gremlin, BlockPos pos, double pace) {
		this.gremlin = gremlin;
		this.pos = pos;
		this.pace = pace;
	}

	/** Call every tick. @return whether it can touch the place by now */
	boolean isThere() {
		gremlin.getLookControl().setLookAt(Vec3.atCenterOf(pos));
		if (isInReach(gremlin.position(), pos)) {
			gremlin.getNavigation().stop();
			return true;
		}
		if (walked++ % PATH_EVERY == 0) {
			Path path = gremlin.getNavigation().createPath(pos, 1);
			Node end = path == null ? null : path.getEndNode();
			gremlin.getNavigation().moveTo(path, pace);
			if (end == null || !isInReach(Vec3.atBottomCenterOf(end.asBlockPos()), pos)) {
				// No way there from here, as far as one can see.
				walked += 3 * PATH_EVERY;
			}
		}
		return false;
	}

	boolean isHopeless() {
		return walked >= GIVES_UP_AFTER;
	}

	private static boolean isInReach(Vec3 feet, BlockPos pos) {
		Vec3 middle = Vec3.atCenterOf(pos);
		double up = middle.y - feet.y;
		return middle.subtract(feet).horizontalDistance() <= ARM && up <= ARM_UP && up >= -ARM_DOWN;
	}
}
