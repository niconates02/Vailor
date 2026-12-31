package com.vailor.wilds.infrastructure.drylife;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/** Hungry, it goes where somebody goes who has killed, but never close. */
final class FollowHunterGoal extends Goal {
	static final double RESPECTFUL = 11;
	private static final double TOO_FAR = 14;
	private static final double LOSES_BEYOND = 40;
	private final Jackal jackal;
	private @Nullable LivingEntity hunter;

	FollowHunterGoal(Jackal jackal) {
		this.jackal = jackal;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		hunter = jackal.hunter();
		return hunter != null && !jackal.isBaby() && jackal.isHungry() && jackal.isActiveNow() && jackal.distanceTo(hunter) > TOO_FAR
				&& jackal.distanceTo(hunter) < LOSES_BEYOND;
	}

	@Override
	public boolean canContinueToUse() {
		return hunter != null && hunter == jackal.hunter() && jackal.isHungry() && jackal.isActiveNow()
				&& jackal.distanceTo(hunter) > RESPECTFUL && jackal.distanceTo(hunter) < LOSES_BEYOND;
	}

	@Override
	public void tick() {
		if (hunter == null) {
			return;
		}
		jackal.getLookControl().setLookAt(hunter, 30, 30);
		if (jackal.getNavigation().isDone() || jackal.getRandom().nextInt(reducedTickDelay(20)) == 0) {
			jackal.getNavigation().moveTo(hunter, 1.1);
		}
	}

	@Override
	public void stop() {
		hunter = null;
		jackal.getNavigation().stop();
	}
}
