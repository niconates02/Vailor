package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Swims straight at a spot, always nose first, without looking for a path. */
final class Swimming {
	private static final float TURNS = 14;
	private static final float TILTS = 9;
	/** What the water leaves of its speed each tick. */
	private static final double DRAG = 0.9;

	private Swimming() {
	}

	/** Call it every tick. @param speed in blocks a tick */
	static void towards(WildAnimal animal, Vec3 to, double speed) {
		animal.getNavigation().stop();
		Vec3 way = to.subtract(animal.position());
		double flat = way.horizontalDistance();
		if (flat > 0.3) {
			float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
			animal.setYRot(Mth.approachDegrees(animal.getYRot(), yaw, TURNS));
			animal.yBodyRot = animal.yHeadRot = animal.getYRot();
		}
		float pitch = Math.clamp((float) -(Mth.atan2(way.y, Math.max(0.01, flat)) * Mth.RAD_TO_DEG), -70F, 70F);
		animal.setXRot(Mth.approachDegrees(animal.getXRot(), pitch, TILTS));
		Vec3 wanted = Vec3.directionFromRotation(animal.getXRot(), animal.getYRot()).scale(Math.min(speed, way.length() * 0.5 + 0.02) / DRAG);
		animal.setDeltaMovement(animal.getDeltaMovement().lerp(wanted, 0.3));
	}
}
