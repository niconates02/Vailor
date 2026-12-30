package com.vailor.stonewake.infrastructure.swamp;

import com.vailor.stonewake.domain.swamp.Mire;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;

/**
 * Looks for somebody to go for, as long as it stands. The game's own creatures look only now and then, by dice: this one would
 * get up for somebody and then stand about for seconds. As a mound it does not look at all, for its mire does.
 */
final class LookOutGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
	private static final int ALWAYS = 0;

	private final SwampGolem golem;

	LookOutGoal(SwampGolem golem, Class<T> whom) {
		super(golem, whom, ALWAYS, true, false, null);
		this.golem = golem;
	}

	@Override
	public boolean canUse() {
		return golem.stage() == Mire.Stage.STANDS && super.canUse();
	}
}
