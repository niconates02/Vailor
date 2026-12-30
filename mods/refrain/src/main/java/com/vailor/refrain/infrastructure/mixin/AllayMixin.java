package com.vailor.refrain.infrastructure.mixin;

import com.vailor.refrain.infrastructure.Colors;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.allay.Allay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Nothing else tells whose child a new allay is. If another mod doubles them its own way, this stays out of it. */
@Mixin(Allay.class)
abstract class AllayMixin {
	@ModifyArg(method = "duplicateAllay", require = 0,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
	private Entity vailor_refrain$inTheColorOfItsParent(Entity child) {
		if (child instanceof Allay allay) {
			Colors.paint(allay, Colors.of((Entity) (Object) this));
		}
		return child;
	}
}
