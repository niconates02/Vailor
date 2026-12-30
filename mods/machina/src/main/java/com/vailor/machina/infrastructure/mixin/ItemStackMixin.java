package com.vailor.machina.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.vailor.machina.infrastructure.metal.Coats;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A coat of tin spares what is under it. */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
	@ModifyReturnValue(method = "processDurabilityChange", at = @At("RETURN"))
	private int vailor_machina$spare(int amount, @Local(argsOnly = true) ServerLevel level) {
		return Coats.worn((ItemStack) (Object) this, amount, level.getRandom());
	}
}
