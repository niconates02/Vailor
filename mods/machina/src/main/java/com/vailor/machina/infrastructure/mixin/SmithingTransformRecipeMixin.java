package com.vailor.machina.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vailor.machina.infrastructure.metal.Coats;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Plated diamond that becomes netherite gets netherite's numbers, and keeps its coat. */
@Mixin(SmithingTransformRecipe.class)
abstract class SmithingTransformRecipeMixin {
	@ModifyReturnValue(method = "assemble(Lnet/minecraft/world/item/crafting/SmithingRecipeInput;)Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"))
	private ItemStack vailor_machina$renew(ItemStack made) {
		return Coats.renewed(made);
	}
}
