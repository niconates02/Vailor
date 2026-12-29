package com.vailor.dread.client.mixin;

import com.vailor.dread.client.FeelingOption;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** One more line at the end of the list. */
@Mixin(AccessibilityOptionsScreen.class)
abstract class AccessibilityOptionsScreenMixin extends OptionsSubScreen {
	private AccessibilityOptionsScreenMixin(Screen lastScreen, Options options, Component title) {
		super(lastScreen, options, title);
	}

	@Inject(method = "addOptions", at = @At("TAIL"))
	private void vailor_dread$addFeeling(CallbackInfo info) {
		list.addBig(FeelingOption.BUTTON);
	}
}
