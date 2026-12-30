package com.vailor.stonewake.infrastructure.base;

import com.vailor.stonewake.domain.Order;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Creeper;

/** Walks up to an enemy and hits it. One that fears creepers does not run after them between two blows. */
public final class StrikeGoal extends MeleeAttackGoal {
	private static final double HURRIES = 1.4;

	private final GuardGolem golem;

	public StrikeGoal(GuardGolem golem) {
		super(golem, HURRIES, true, golem.blowEvery());
		this.golem = golem;
	}

	@Override
	public boolean canUse() {
		return isAllowed() && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return isAllowed() && super.canContinueToUse();
	}

	private boolean isAllowed() {
		return golem.order() != Order.REST && golem.isFree();
	}

	@Override
	protected boolean isTimeToAttack() {
		return golem.canStrike() && super.isTimeToAttack();
	}

	@Override
	public void tick() {
		LivingEntity target = golem.getTarget();
		if (target instanceof Creeper && golem.fearsCreepers() && getTicksUntilNextAttack() > 5) {
			golem.getLookControl().setLookAt(target, 30, 30);
			golem.getNavigation().stop();
		}
		super.tick();
	}
}
