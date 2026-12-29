package com.vailor.encore.infrastructure.animal;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

/** Keeps a loose group together without a leader: a stray goes to where the others are. */
public final class StayTogetherGoal extends Goal {
	private static final int LOOK_EVERY = 60;
	private static final double SEES = 26;
	private final Animal animal;
	private final double looseness;

	/** @param looseness blocks from the middle of the group that still feel close enough */
	public StayTogetherGoal(Animal animal, double looseness) {
		this.animal = animal;
		this.looseness = looseness;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (animal instanceof TamableAnimal pet && pet.isTame() || animal.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0) {
			return false;
		}
		List<? extends Animal> kin = animal.level().getEntitiesOfClass(animal.getClass(), animal.getBoundingBox().inflate(SEES, SEES / 2, SEES),
				other -> other != animal && other.isAlive());
		if (kin.isEmpty()) {
			return false;
		}
		Vec3 middle = Vec3.ZERO;
		for (Animal other : kin) {
			middle = middle.add(other.position());
		}
		middle = middle.scale(1.0 / kin.size());
		return animal.distanceToSqr(middle) > looseness * looseness && animal.getNavigation().moveTo(middle.x, middle.y, middle.z, 1.1);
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
