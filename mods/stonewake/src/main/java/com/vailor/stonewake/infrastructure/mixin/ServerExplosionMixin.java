package com.vailor.stonewake.infrastructure.mixin;

import com.vailor.stonewake.infrastructure.obsidian.ObsidianGolem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Creatures give no cover from a blast. One of obsidian does. */
@Mixin(ServerExplosion.class)
abstract class ServerExplosionMixin {
	@Inject(method = "getSeenPercent", at = @At("RETURN"), cancellable = true)
	private static void vailor_stonewake$takeCover(Vec3 center, Entity entity, CallbackInfoReturnable<Float> info) {
		if (info.getReturnValueF() > 0 && ObsidianGolem.covers(center, entity)) {
			info.setReturnValue(0F);
		}
	}
}
