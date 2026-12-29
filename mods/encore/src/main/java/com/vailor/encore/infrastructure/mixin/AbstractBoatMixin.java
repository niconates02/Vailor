package com.vailor.encore.infrastructure.mixin;

import com.vailor.encore.infrastructure.penguin.BoatEscort;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Rowing forward pushes harder with penguins alongside. Boats have no attribute for speed, nor Fabric an event.
 * Not a ModifyConstant: only one mod can have that on the same number, and the game would not start with a second. */
@Mixin(AbstractBoat.class)
abstract class AbstractBoatMixin {
	@ModifyExpressionValue(method = "controlBoat", at = @At(value = "CONSTANT", args = "floatValue=0.04"))
	private float vailor_encore$escorted(float push) {
		return push * BoatEscort.boost((AbstractBoat) (Object) this);
	}
}
