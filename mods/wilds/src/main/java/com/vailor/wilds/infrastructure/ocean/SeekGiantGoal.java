package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.infrastructure.kit.FairGame;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/**
 * A hungry whale takes on prey that can stand up to it. Such prey lives alone, so the ordinary hunt, which leaves
 * the last few in peace, would never begin. Here the fight begins, and {@link SnapUpGoal} spares the last few.
 */
final class SeekGiantGoal extends Goal {
	private static final int LOOKS_EVERY = 60;
	private final SpermWhale whale;
	private @Nullable LivingEntity giant;

	SeekGiantGoal(SpermWhale whale) {
		this.whale = whale;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	@Override
	public boolean canUse() {
		if (whale.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0 || whale.isBaby() || !whale.isHungry()) {
			return false;
		}
		double range = whale.getAttributeValue(Attributes.FOLLOW_RANGE);
		giant = whale.level().getEntitiesOfClass(LivingEntity.class, whale.getBoundingBox().inflate(range, range / 2, range),
						other -> other.isAlive() && whale.putsUpAFight(other) && !other.isBaby() && !FairGame.isKept(other) && whale.canAttack(other)).stream()
				.min(Comparator.comparingDouble(whale::distanceToSqr)).filter(other -> whale.getSensing().hasLineOfSight(other)).orElse(null);
		return giant != null;
	}

	@Override
	public void start() {
		whale.setTarget(giant);
	}

	@Override
	public boolean canContinueToUse() {
		return giant != null && giant.isAlive() && whale.getTarget() == giant && !FairGame.isKept(giant);
	}

	@Override
	public void stop() {
		if (whale.getTarget() == giant) {
			whale.setTarget(null);
		}
		giant = null;
	}
}
