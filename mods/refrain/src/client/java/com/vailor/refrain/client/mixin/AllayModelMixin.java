package com.vailor.refrain.client.mixin;

import com.vailor.refrain.client.Looks;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.allay.AllayModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AllayRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets a gray one droop, on top of whatever the game had it do. While it dances it has no cares. preview.py draws the same pose. */
@Mixin(AllayModel.class)
abstract class AllayModelMixin extends EntityModel<AllayRenderState> {
	@Shadow
	@Final
	private ModelPart head;
	@Shadow
	@Final
	private ModelPart right_arm;
	@Shadow
	@Final
	private ModelPart left_arm;
	@Shadow
	@Final
	private ModelPart right_wing;
	@Shadow
	@Final
	private ModelPart left_wing;

	private AllayModelMixin(ModelPart root) {
		super(root);
	}

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AllayRenderState;)V", at = @At("TAIL"), require = 0)
	private void vailor_refrain$droop(AllayRenderState state, CallbackInfo info) {
		Float cheer = state.getData(Looks.CHEER);
		if (cheer == null || state.isDancing || cheer >= 1) {
			return;
		}
		float droop = 1 - cheer;
		float still = 1 - Math.min(state.walkAnimationSpeed / .3F, 1);
		float hanging = droop * (1 - state.holdingAnimationProgress);
		head.xRot = Math.max(head.xRot, Math.min(head.xRot + .4F * droop, 1));
		// Tips down and folded behind the back, with a weaker beat.
		right_wing.xRot = Mth.lerp(droop, right_wing.xRot, -.45F);
		left_wing.xRot = Mth.lerp(droop, left_wing.xRot, -.45F);
		right_wing.yRot = Mth.lerp(.65F * droop, right_wing.yRot, -.35F);
		left_wing.yRot = Mth.lerp(.65F * droop, left_wing.yRot, .35F);
		right_arm.zRot = Mth.lerp(hanging, right_arm.zRot, .06F);
		left_arm.zRot = Mth.lerp(hanging, left_arm.zRot, -.06F);
		right_arm.xRot -= .12F * hanging;
		left_arm.xRot -= .12F * hanging;
		// Lower, and up and down half as fast.
		float beat = state.ageInTicks * 9 * Mth.DEG_TO_RAD;
		root.y += droop * (1 + .25F * still * (Mth.cos(beat / 2) - Mth.cos(beat)));
	}
}
