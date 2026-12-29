package com.vailor.wilds.infrastructure.kit;

import com.vailor.wilds.domain.animal.BloodScent;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Goes after hurt swimmers it cannot even see yet: any player, or its usual prey when hungry. */
public final class FollowBlood extends Goal {
	private static final int SNIFF_EVERY = 40;
	private final WildAnimal animal;
	private final BloodScent scent;
	private @Nullable LivingEntity source;

	public FollowBlood(WildAnimal animal, BloodScent scent) {
		this.animal = animal;
		this.scent = scent;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	@Override
	public boolean canUse() {
		if (animal.getRandom().nextInt(reducedTickDelay(SNIFF_EVERY)) != 0
				|| animal.isBaby() || animal.isTame() || animal.isCalm() || !animal.isInWater()) {
			return false;
		}
		double range = scent.farthest();
		TagKey<EntityType<?>> prey = animal.prey();
		boolean hungry = animal.isHungry() && prey != null;
		List<LivingEntity> around = animal.level().getEntitiesOfClass(LivingEntity.class,
				animal.getBoundingBox().inflate(range, range / 2, range),
				e -> e != animal && e.isInWater() && !e.isPassenger() && (e instanceof Player || hungry && e.is(prey)));
		source = null;
		double strongest = 0;
		for (LivingEntity swimmer : around) {
			double strength = scent.strength(1 - swimmer.getHealth() / swimmer.getMaxHealth(), animal.distanceTo(swimmer));
			if (strength > strongest && animal.canAttack(swimmer) && (swimmer instanceof Player player
					? !player.isCreative() : animal.habits().diet().mayTake(FairGame.quarry(swimmer, around)))) {
				strongest = strength;
				source = swimmer;
			}
		}
		return source != null;
	}

	@Override
	public void start() {
		animal.setTarget(source);
	}

	@Override
	public boolean canContinueToUse() {
		return source != null && source.isAlive() && animal.getTarget() == source;
	}

	@Override
	public void stop() {
		if (animal.getTarget() == source) {
			animal.setTarget(null);
		}
		source = null;
	}
}
