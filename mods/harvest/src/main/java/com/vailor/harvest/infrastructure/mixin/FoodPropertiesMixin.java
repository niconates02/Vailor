package com.vailor.harvest.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vailor.harvest.infrastructure.PlayerMeals;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The one place every eaten item passes through; Fabric has no event for it. */
@Mixin(FoodProperties.class)
abstract class FoodPropertiesMixin {
	@WrapOperation(method = "onConsume", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/food/FoodData;eat(Lnet/minecraft/world/food/FoodProperties;)V"))
	private void vailor_harvest$rememberMeal(FoodData foodData, FoodProperties food, Operation<Void> eat,
			Level level, LivingEntity user, ItemStack stack, Consumable consumable) {
		eat.call(foodData, user instanceof ServerPlayer player ? PlayerMeals.eat(player, stack, food) : food);
	}
}
