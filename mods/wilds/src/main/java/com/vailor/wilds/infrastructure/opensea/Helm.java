package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.domain.ocean.SwimDepth;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Steers a large fish. It holds a course and a height, feels ahead for ground now and then, and turns in
 * wide bends. Path-finding would measure its whole body at every step of the way. Its goals share one helm.
 */
final class Helm {
	private static final int FEEL_EVERY = 10;
	private static final double CLIMB = 0.08;
	private final OpenSeaAnimal fish;
	private final double speed;
	private final float turn;
	private final double feelsAhead;
	private float course;
	private double height;
	private double below;
	private int turning = 1;
	private boolean blocked;
	private SwimDepth depth = new SwimDepth(0, 0, 0);

	/**
	 * @param speed      blocks per tick
	 * @param turn       degrees per tick
	 * @param feelsAhead blocks from its middle
	 */
	Helm(OpenSeaAnimal fish, double speed, float turn, double feelsAhead) {
		this.fish = fish;
		this.speed = speed;
		this.turn = turn;
		this.feelsAhead = feelsAhead;
	}

	double speed() {
		return speed;
	}

	/** Forgets where it was going. */
	void take(double below) {
		course = fish.getYRot();
		this.below = below;
		blocked = false;
		look();
	}

	/** Straight on, or this many degrees to the right of it. */
	void bend(float degrees) {
		course = fish.getYRot() + degrees;
	}

	void headFor(double x, double z) {
		if (!blocked) {
			course = yawTo(x - fish.getX(), z - fish.getZ());
		}
	}

	void headAwayFrom(Vec3 danger) {
		headFor(2 * fish.getX() - danger.x, 2 * fish.getZ() - danger.z);
	}

	/** Keeps this far under the surface, or as near to it as the ground allows. */
	void keepBelow(double below) {
		this.below = below;
	}

	/** Keeps at the height of somebody else, but always in the water and clear of the ground. */
	void levelWith(Entity other) {
		below = depth.surface() - depth.height() - other.getY();
	}

	private static float yawTo(double east, double south) {
		return (float) (Mth.atan2(south, east) * Mth.RAD_TO_DEG) - 90;
	}

	/** To be called every tick while it swims. */
	void steer(double pace) {
		if ((fish.tickCount + fish.getId()) % FEEL_EVERY == 0) {
			look();
			feelAhead();
		}
		height = depth.cruising(Math.max(0.3, below));
		fish.setYRot(Mth.approachDegrees(fish.getYRot(), course, turn));
		fish.yBodyRot = fish.yHeadRot = fish.getYRot();
		double going = speed * (blocked ? 0.4 : pace);
		Vec3 ahead = Vec3.directionFromRotation(0, fish.getYRot()).scale(going);
		double climb = Math.clamp((height - fish.getY()) * 0.04, -CLIMB, CLIMB);
		fish.setDeltaMovement(fish.getDeltaMovement().lerp(new Vec3(ahead.x, climb, ahead.z), 0.25));
		float pitch = (float) (-Mth.atan2(climb, Math.max(going, 0.06)) * Mth.RAD_TO_DEG);
		fish.setXRot(Mth.approachDegrees(fish.getXRot(), Math.clamp(pitch, -35, 35), 1.5F));
	}

	private void look() {
		depth = OpenWater.depth(fish);
	}

	private void feelAhead() {
		boolean was = blocked;
		blocked = !isOpen(fish.getYRot());
		if (blocked) {
			if (!was) {
				turning = isOpen(fish.getYRot() + 60) ? 1 : isOpen(fish.getYRot() - 60) ? -1 : turning;
			}
			course = fish.getYRot() + turning * 45;
		}
	}

	/** Room for its whole body a little way off, all of it in water deep enough. */
	private boolean isOpen(float yaw) {
		AABB there = fish.getBoundingBox().deflate(0.1).move(Vec3.directionFromRotation(0, yaw).scale(feelsAhead));
		BlockPos bottom = BlockPos.containing(there.getCenter().x, there.minY, there.getCenter().z);
		return fish.level().hasChunkAt(bottom) && OpenWater.isWater(fish.level(), bottom) && fish.level().noBlockCollision(fish, there);
	}
}
