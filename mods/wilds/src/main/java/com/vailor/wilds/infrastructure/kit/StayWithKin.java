package com.vailor.wilds.infrastructure.kit;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Keeps a loose group together with no leader and no saved herd: strays drift to where the others are. */
public final class StayWithKin extends Goal {
	private static final int LOOK_EVERY = 60;
	private final WildAnimal animal;
	private final double looseness;
	private final double sight;

	/** @param looseness blocks from the middle of the group that still feel close enough */
	public StayWithKin(WildAnimal animal, double looseness, double sight) {
		this.animal = animal;
		this.looseness = looseness;
		this.sight = sight;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (animal.isTame() || animal.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0) {
			return false;
		}
		List<? extends WildAnimal> kin = animal.level().getEntitiesOfClass(animal.getClass(),
				animal.getBoundingBox().inflate(sight, sight / 2, sight), e -> e != animal && e.isAlive());
		if (kin.isEmpty()) {
			return false;
		}
		Vec3 middle = Vec3.ZERO;
		for (WildAnimal other : kin) {
			middle = middle.add(other.position());
		}
		middle = middle.scale(1.0 / kin.size());
		return animal.distanceToSqr(middle) > looseness * looseness
				&& animal.getNavigation().moveTo(middle.x, middle.y, middle.z, 1.1);
	}

	@Override
	public boolean canContinueToUse() {
		return !animal.getNavigation().isDone();
	}

	@Override
	public void stop() {
		animal.getNavigation().stop();
	}
}
