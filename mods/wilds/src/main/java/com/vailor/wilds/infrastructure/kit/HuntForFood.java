package com.vailor.wilds.infrastructure.kit;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/** When hungry and awake, picks the nearest animal its diet allows. A fed hunter never even looks. */
final class HuntForFood extends Goal {
	private static final int LOOK_EVERY = 40;
	private final WildAnimal animal;
	private @Nullable LivingEntity prey;

	HuntForFood(WildAnimal animal) {
		this.animal = animal;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	@Override
	public boolean canUse() {
		if (animal.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0
				|| animal.isBaby() || animal.isTame() || !animal.isHungry() || !animal.isActiveNow()) {
			return false;
		}
		TagKey<EntityType<?>> tag = animal.prey();
		double range = animal.getAttributeValue(Attributes.FOLLOW_RANGE);
		List<LivingEntity> around = animal.level().getEntitiesOfClass(LivingEntity.class,
				animal.getBoundingBox().inflate(range, range / 2, range), e -> e != animal && e.isAlive() && e.is(tag));
		prey = around.stream()
				.filter(e -> animal.habits().diet().mayTake(FairGame.quarry(e, around)) && animal.canAttack(e))
				.sorted(Comparator.comparingDouble(animal::distanceToSqr)).limit(4)
				.filter(e -> animal.getSensing().hasLineOfSight(e)).findFirst().orElse(null);
		return prey != null;
	}

	@Override
	public void start() {
		animal.setTarget(prey);
	}

	@Override
	public boolean canContinueToUse() {
		return prey != null && prey.isAlive() && animal.getTarget() == prey && !FairGame.isKept(prey)
				|| animal.isHolding();
	}

	@Override
	public void stop() {
		if (animal.getTarget() == prey) {
			animal.setTarget(null);
		}
		prey = null;
	}
}
