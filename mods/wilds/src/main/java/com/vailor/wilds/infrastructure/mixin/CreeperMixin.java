package com.vailor.wilds.infrastructure.mixin;

import com.vailor.wilds.infrastructure.pets.cats.HouseCat;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Creepers run from our cats as from the game's own, which they know by class. */
@Mixin(Creeper.class)
abstract class CreeperMixin extends Monster {
	private CreeperMixin(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Inject(method = "registerGoals", at = @At("TAIL"))
	private void vailor_wilds$fearCats(CallbackInfo info) {
		goalSelector.addGoal(3, new AvoidEntityGoal<>(this, HouseCat.class, 6, 1, 1.2));
	}
}
