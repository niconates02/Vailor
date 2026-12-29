package com.vailor.pack.gametest.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the photo test out of the owner's sight. The game makes its window hidden and shows it in this one place, so
 * without it nothing pops up or takes the keyboard, and the pictures are drawn all the same.
 */
@Mixin(Window.class)
public abstract class WindowMixin {
	@Inject(method = "show", at = @At("HEAD"), cancellable = true)
	private void vailor$stayHidden(CallbackInfo callback) {
		callback.cancel();
	}
}
