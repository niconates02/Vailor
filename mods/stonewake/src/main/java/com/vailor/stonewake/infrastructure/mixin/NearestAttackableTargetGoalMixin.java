package com.vailor.stonewake.infrastructure.mixin;

import com.vailor.stonewake.infrastructure.Golem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whoever hunts iron golems, of whatever mod, hunts our clay and hay golems too. */
@Mixin(NearestAttackableTargetGoal.class)
abstract class NearestAttackableTargetGoalMixin extends TargetGoal {
	@Shadow
	@Final
	protected Class<?> targetType;
	@Shadow
	protected @Nullable LivingEntity target;

	private NearestAttackableTargetGoalMixin() {
		super(null, false);
	}

	@Shadow
	protected abstract AABB getTargetSearchArea(double followDistance);

	@Shadow
	private TargetingConditions getTargetConditions() {
		throw new AssertionError();
	}

	@Inject(method = "findTarget", at = @At("TAIL"))
	private void vailor_stonewake$findOurs(CallbackInfo info) {
		if (target == null && targetType == IronGolem.class && mob.level() instanceof ServerLevel level) {
			target = level.getNearestEntity(level.getEntitiesOfClass(Golem.class, getTargetSearchArea(getFollowDistance()), Golem::isPrey), getTargetConditions(), mob,
					mob.getX(), mob.getEyeY(), mob.getZ());
		}
	}
}
