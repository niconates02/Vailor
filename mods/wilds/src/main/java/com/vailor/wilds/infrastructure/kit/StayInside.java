package com.vailor.wilds.infrastructure.kit;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Keeps a pet in its place while the door of its {@link PetHome} is shut. It sleeps there when it is time to. */
public final class StayInside extends Goal {
	private static final double GLIDE = 0.06;
	private static final double SETTLED = 0.02;
	private static final double RISE = 0.1;
	/** Lower than this it is still on its way in from below, with no floor under it. */
	private static final double BELOW_THE_FLOOR = 0.03;
	private final WildAnimal pet;
	private final boolean sits;

	/** @param sits whether it crouches while it is in there */
	public StayInside(WildAnimal pet, boolean sits) {
		this.pet = pet;
		this.sits = sits;
		setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return pet.keeping().isShutIn();
	}

	@Override
	public boolean isInterruptable() {
		return false;
	}

	@Override
	public void start() {
		pet.getNavigation().stop();
		pet.setTarget(null);
		pet.keeping().arrived();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		BlockPos bed = pet.keeping().bed();
		Vec3 place = pet.keeping().place();
		if (bed == null || place == null) {
			return;
		}
		Vec3 way = place.subtract(pet.position());
		double off = way.horizontalDistance();
		if (way.y > BELOW_THE_FLOOR) {
			double far = Math.min(off, GLIDE) / Math.max(off, GLIDE);
			pet.setDeltaMovement(way.x * far, Math.min(way.y + 0.02, RISE), way.z * far);
			return;
		}
		if (off > SETTLED) {
			double far = Math.min(off, GLIDE) / off;
			pet.setDeltaMovement(way.x * far, pet.getDeltaMovement().y, way.z * far);
		} else {
			BlockState state = pet.level().getBlockState(bed);
			float yaw = state.getBlock() instanceof PetHome home ? home.facing(state) : pet.getYRot();
			pet.setYRot(Mth.approachDegrees(pet.getYRot(), yaw, 10));
			pet.yBodyRot = pet.getYRot();
		}
		pet.setResting(!pet.isActiveNow());
		if (sits) {
			pet.setInSittingPose(true);
		}
	}

	@Override
	public void stop() {
		pet.setResting(false);
		if (sits) {
			pet.setInSittingPose(pet.isOrderedToSit());
		}
	}
}
