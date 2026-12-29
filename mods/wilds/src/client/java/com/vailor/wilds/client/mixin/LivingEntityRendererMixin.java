package com.vailor.wilds.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.wilds.infrastructure.kit.Jaws;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lays whoever is held in an animal's jaws out in front of it, and turns them with it in the roll. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
	/** The holder's roll in radians. Absent for anyone not held. */
	@Unique
	private static final RenderStateDataKey<Float> HELD = RenderStateDataKey.create(() -> "vailor_wilds:held");

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("TAIL"))
	private void vailor_wilds$noticeJaws(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo info) {
		WildAnimal holder = Jaws.holderOf(entity);
		state.setData(HELD, holder == null ? null : holder.roll(partialTicks));
		if (holder != null) {
			state.bodyRot = Mth.rotLerp(partialTicks, holder.yBodyRotO, holder.yBodyRot);
		}
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
			at = @At("TAIL"))
	private void vailor_wilds$layInJaws(LivingEntityRenderState state, PoseStack pose, float bodyRot, float scale, CallbackInfo info) {
		Float roll = state.getData(HELD);
		if (roll == null) {
			return;
		}
		if (state instanceof HumanoidRenderState person) {
			// Not sitting, whatever the game thinks of its passengers.
			person.isPassenger = false;
		}
		pose.translate(0, 0.3F, 0);
		pose.rotateDegrees(Axis.ZP, roll * Mth.RAD_TO_DEG);
		pose.rotateDegrees(Axis.XP, -90);
	}
}
