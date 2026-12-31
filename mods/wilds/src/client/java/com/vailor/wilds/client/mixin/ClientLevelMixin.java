package com.vailor.wilds.client.mixin;

import com.vailor.wilds.client.sandstorm.SandstormFog;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fabric lets a mod change the attributes of a dimension, but not lay weather over them. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@Inject(method = "addEnvironmentAttributeLayers", at = @At("RETURN"))
	private void vailor_wilds$addSandstorm(EnvironmentAttributeSystem.Builder layers, CallbackInfoReturnable<EnvironmentAttributeSystem.Builder> info) {
		SandstormFog.addTo(layers);
	}
}
