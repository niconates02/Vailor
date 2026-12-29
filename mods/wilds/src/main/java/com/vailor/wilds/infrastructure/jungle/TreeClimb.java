package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.infrastructure.pets.HandyPet;
import com.vailor.wilds.infrastructure.pets.Trees;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One trip up a tree: walk to the trunk, climb, hold on at the top. Shared by the monkey's goals. */
final class TreeClimb {
	private static final int LONGEST_WALK = 200;
	private final HandyPet climber;
	private final double speed;
	private Trees.@Nullable Climb way;
	private int walked;
	private boolean up;

	TreeClimb(HandyPet climber, double speed) {
		this.climber = climber;
		this.speed = speed;
	}

	/** Looks for a tree. It searches blocks, so call it once per trip. */
	boolean begin(int range, int height) {
		way = Trees.climbNear(climber.level(), climber.blockPosition(), range, height).orElse(null);
		walked = 0;
		up = false;
		return way != null;
	}

	void tick() {
		if (way == null) {
			return;
		}
		Vec3 foot = Vec3.atBottomCenterOf(way.foot());
		Vec3 top = Vec3.atBottomCenterOf(way.top());
		boolean atTrunk = Math.hypot(foot.x - climber.getX(), foot.z - climber.getZ()) < 0.6 && climber.getY() > foot.y - 1.1;
		if (atTrunk) {
			// Straight up in the middle of the free column beside the trunk.
			boolean lined = Math.hypot(foot.x - climber.getX(), foot.z - climber.getZ()) < 0.15;
			up = climber.position().distanceToSqr(top) < 0.05;
			if (!climber.climbTowards(lined ? top : new Vec3(foot.x, climber.getY() + 0.05, foot.z))) {
				way = null;
			}
		} else if (++walked > LONGEST_WALK) {
			way = null;
		} else {
			climber.walkRightTo(foot, speed);
		}
	}

	boolean isUp() {
		return up;
	}

	/** The tree was cut down or cannot be reached. */
	boolean hasFailed() {
		return way == null;
	}
}
