package com.vailor.stonewake.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.vailor.stonewake.infrastructure.clay.ClayGolem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An animal that a clay golem calls through a gate walks there by itself. Its lead would pull it into the fence. */
@Mixin(Entity.class)
abstract class EntityMixin {
	@WrapWithCondition(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Leashable;tickLeash(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)V"))
	private boolean vailor_stonewake$walkBySelf(ServerLevel level, Entity one) {
		return !ClayGolem.isCallingIn(one);
	}
}
