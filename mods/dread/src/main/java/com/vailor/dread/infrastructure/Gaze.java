package com.vailor.dread.infrastructure;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

public final class Gaze {
	/** Cosine of about 35 degrees: roughly what fits on the player's screen, not just the crosshair. */
	private static final double IN_VIEW = 0.82;

	private Gaze() {
	}

	/** Whether {@code target} is in the viewer's view. The ray is only cast if the angle already fits. */
	static boolean sees(LivingEntity viewer, Entity target) {
		return sees(viewer, target, IN_VIEW);
	}

	/** The same for a view of another width, given as the cosine of half its angle. */
	public static boolean sees(LivingEntity viewer, Entity target, double inView) {
		Vec3 toTarget = new Vec3(target.getX() - viewer.getX(), target.getEyeY() - viewer.getEyeY(), target.getZ() - viewer.getZ());
		if (viewer.getViewVector(1).dot(toTarget.normalize()) < inView) {
			return false;
		}
		return viewer.hasLineOfSight(target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, target.getEyeY());
	}
}
