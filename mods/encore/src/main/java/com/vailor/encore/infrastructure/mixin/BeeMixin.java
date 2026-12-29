package com.vailor.encore.infrastructure.mixin;

import com.vailor.encore.infrastructure.moobloom.VisitMoobloomGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game's bees know flowers only as blocks. This shows them one that walks. */
@Mixin(Bee.class)
abstract class BeeMixin extends Animal {
	private BeeMixin(EntityType<? extends Animal> type, Level level) {
		super(type, level);
	}

	@Shadow
	private void setHasNectar(boolean hasNectar) {
		throw new AssertionError();
	}

	@Inject(method = "registerGoals", at = @At("TAIL"))
	private void vailor_encore$visitMooblooms(CallbackInfo info) {
		goalSelector.addGoal(3, new VisitMoobloomGoal((Bee) (Object) this, () -> setHasNectar(true)));
	}
}
