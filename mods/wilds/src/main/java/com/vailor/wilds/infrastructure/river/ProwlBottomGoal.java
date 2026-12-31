package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Swims from place to place, always with its belly to the mud. */
public final class ProwlBottomGoal extends RandomSwimmingGoal {
	private static final int DEEPEST = 16;

	public ProwlBottomGoal(PathfinderMob fish, double speed, int interval) {
		super(fish, speed, interval);
	}

	@Override
	protected @Nullable Vec3 getPosition() {
		if (mob instanceof WildAnimal animal && animal.isResting()) {
			return null;
		}
		Vec3 somewhere = super.getPosition();
		if (somewhere == null) {
			return null;
		}
		BlockPos.MutableBlockPos pos = BlockPos.containing(somewhere).mutable();
		for (int i = 0; i < DEEPEST && mob.level().getFluidState(pos.below()).is(FluidTags.WATER); i++) {
			pos.move(0, -1, 0);
		}
		return Vec3.atBottomCenterOf(pos);
	}
}
