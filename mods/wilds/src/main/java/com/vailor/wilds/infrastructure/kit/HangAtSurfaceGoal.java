package com.vailor.wilds.infrastructure.kit;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/** Floats still with only its eyes and back out of the water. Give it a low priority. */
public final class HangAtSurfaceGoal extends Goal {
	private static final int DEEPEST = 12;
	private final WildAnimal animal;
	private final double showing;

	/** @param showing share of its height above the water */
	public HangAtSurfaceGoal(WildAnimal animal, double showing) {
		this.animal = animal;
		this.showing = showing;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		return animal.isInWater() && animal.getTarget() == null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		BlockPos.MutableBlockPos pos = animal.blockPosition().mutable();
		double surface = Double.NaN;
		for (int i = 0; i < DEEPEST; i++, pos.move(0, 1, 0)) {
			FluidState fluid = animal.level().getFluidState(pos);
			if (!fluid.is(FluidTags.WATER)) {
				break;
			}
			surface = pos.getY() + fluid.getHeight(animal.level(), pos);
		}
		if (!Double.isNaN(surface)) {
			double rise = surface - animal.getBbHeight() * (1 - showing) - animal.getY();
			Vec3 drift = animal.getDeltaMovement();
			animal.setDeltaMovement(drift.x, Math.clamp(rise * 0.2, -0.06, 0.06), drift.z);
			animal.setXRot(animal.getXRot() * 0.8F);
		}
	}
}
