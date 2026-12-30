package com.vailor.machina.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.vailor.machina.infrastructure.metal.Coats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Silver plating bites as an enchantment would: with every kind of weapon, and less in a hurried blow. */
@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperMixin {
	@ModifyReturnValue(method = "modifyDamage", at = @At("RETURN"))
	private static float vailor_machina$bite(float damage, @Local(argsOnly = true) ItemStack weapon, @Local(argsOnly = true) Entity victim) {
		return Coats.struck(weapon, victim, damage);
	}
}
