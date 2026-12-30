package com.vailor.machina.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.vailor.machina.infrastructure.metal.Coats;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Piglins do not look below the gold. */
@Mixin(PiglinAi.class)
abstract class PiglinAiMixin {
	@ModifyReturnValue(method = "isWearingSafeArmor", at = @At("RETURN"))
	private static boolean vailor_machina$gilded(boolean safe, @Local(argsOnly = true) LivingEntity wearer) {
		if (safe) {
			return true;
		}
		for (EquipmentSlot slot : EquipmentSlotGroup.ARMOR) {
			if (Coats.calmsPiglins(wearer.getItemBySlot(slot))) {
				return true;
			}
		}
		return false;
	}
}
