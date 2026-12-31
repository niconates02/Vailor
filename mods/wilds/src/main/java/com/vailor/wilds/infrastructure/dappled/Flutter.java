package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** One short flight of a bird that otherwise walks: straight up and then across to a higher place, or gliding down to a lower one. */
final class Flutter {
	private static final double SPEED = 0.3;
	private static final double CLEARS_BY = 0.9;
	private static final double BACKS_OUT = 0.15;
	private final WildAnimal bird;
	private final Vec3 to;
	private final boolean rises;
	private boolean high;

	Flutter(WildAnimal bird, Vec3 to) {
		this.bird = bird;
		this.to = to;
		this.rises = to.y > bird.getY();
	}

	/** One tick of the way. Whether it has landed there. */
	boolean fly() {
		Vec3 way = to.subtract(bird.position());
		double left = way.horizontalDistance();
		if (left < 0.8 && bird.onGround() && Math.abs(way.y) < 1) {
			return true;
		}
		high |= bird.getY() > to.y + CLEARS_BY * 0.7;
		double wanted = rises ? left < 0.5 && high ? to.y - 1 : to.y + CLEARS_BY : to.y + Math.min(left * 0.7, 8) - 0.5;
		double climb = Math.clamp((wanted - bird.getY()) * 0.25, -0.25, 0.35);
		if (bird.horizontalCollision) {
			climb = 0.35;
		}
		double speed = rises && !high ? 0 : Math.min(SPEED, left);
		if (rises && !high && bird.verticalCollision && !bird.onGround()) {
			// It took off beside a tree and has a leaf over one shoulder: back out from under it.
			speed = -BACKS_OUT;
		}
		bird.setDeltaMovement(left < 0.05 ? 0 : way.x / left * speed, climb, left < 0.05 ? 0 : way.z / left * speed);
		if (left > 0.5) {
			bird.setYRot(Mth.approachDegrees(bird.getYRot(), (float) Math.toDegrees(Mth.atan2(way.z, way.x)) - 90, 15));
			bird.yBodyRot = bird.getYRot();
		}
		return false;
	}
}
