package com.vailor.stonewake.infrastructure.mixin;

import com.vailor.stonewake.infrastructure.Golem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Slimes hurt by bumping into things, and only into iron golems. Ours would be chased for ever. */
@Mixin(AbstractCubeMob.class)
abstract class AbstractCubeMobMixin {
	@Shadow
	protected abstract boolean canDealDamage();

	@Shadow
	protected abstract void dealDamage(LivingEntity target);

	@Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("TAIL"))
	private void vailor_stonewake$bump(Entity entity, CallbackInfo info) {
		if (entity instanceof Golem golem && golem.isPrey() && canDealDamage()) {
			dealDamage(golem);
		}
	}
}
