package com.vailor.pack.gametest.mixin;

import com.vailor.pack.gametest.Meter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Says whose turn it is, so that the {@link Meter} knows for whom the server works. Riders count for what they sit on. */
@Mixin(ServerLevel.class)
public abstract class WhoseTurnMixin {
	@Inject(method = "tickNonPassenger", at = @At("HEAD"))
	private void vailor$begins(Entity entity, CallbackInfo callback) {
		Meter.turn = entity.getType();
	}

	@Inject(method = "tickNonPassenger", at = @At("RETURN"))
	private void vailor$ends(Entity entity, CallbackInfo callback) {
		Meter.turn = null;
	}
}
