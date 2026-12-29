package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The last few blocks to something. The kit's swimmers only steer along a path, and a path is too coarse
 * to touch anything small.
 */
final class StraightAhead {
	private static final double EAGERNESS = 0.25;
	private static final float TURNS = 25;

	private StraightAhead() {
	}

	/** One tick's push of the animal's middle towards a point, up to so many blocks per tick. */
	static void rush(WildAnimal animal, Vec3 to, double blocksPerTick) {
		animal.getNavigation().stop();
		Vec3 way = to.subtract(animal.getBoundingBox().getCenter());
		Vec3 speed = way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize().scale(Math.min(blocksPerTick, way.length()));
		Vec3 now = animal.getDeltaMovement();
		Vec3 next = now.lerp(speed, EAGERNESS);
		animal.setDeltaMovement(animal.isInWater() ? next : new Vec3(next.x, now.y, next.z));
		if (way.horizontalDistanceSqr() > 0.01) {
			float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
			animal.setYRot(Mth.approachDegrees(animal.getYRot(), yaw, TURNS));
		}
	}
}
