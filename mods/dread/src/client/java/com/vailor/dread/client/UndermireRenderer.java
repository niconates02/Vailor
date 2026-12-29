package com.vailor.dread.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.dread.DreadMod;
import com.vailor.dread.infrastructure.Undermire;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

final class UndermireRenderer extends MobRenderer<Undermire, UndermireRenderState, UndermireModel> {
	private static final Identifier TEXTURE = DreadMod.id("textures/entity/undermire.png");
	private static final float TICKS_TO_DIE = 20;

	UndermireRenderer(EntityRendererProvider.Context context) {
		super(context, new UndermireModel(context.bakeLayer(UndermireModel.LAYER)), 0.9F);
	}

	@Override
	public UndermireRenderState createRenderState() {
		return new UndermireRenderState();
	}

	@Override
	public void extractRenderState(Undermire entity, UndermireRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.rear = entity.posture().rear(partialTicks);
		state.fall = entity.posture().fall(partialTicks);
		state.alert = entity.posture().alert(partialTicks);
	}

	/** Its box is the size of the hump. What it throws over and in front of itself reaches much further. */
	@Override
	protected AABB getBoundingBoxForCulling(Undermire entity, float partialTicks) {
		return super.getBoundingBoxForCulling(entity, partialTicks).inflate(2.5);
	}

	/** It does not topple over. It runs back into the mud. */
	@Override
	protected float getFlipDegrees() {
		return 0;
	}

	@Override
	protected void scale(UndermireRenderState state, PoseStack poseStack) {
		float melted = Math.min(state.deathTime / TICKS_TO_DIE, 1);
		poseStack.scale(1 + 0.35F * melted, 1 - 0.85F * melted, 1 + 0.35F * melted);
	}

	@Override
	public Identifier getTextureLocation(UndermireRenderState state) {
		return TEXTURE;
	}
}
