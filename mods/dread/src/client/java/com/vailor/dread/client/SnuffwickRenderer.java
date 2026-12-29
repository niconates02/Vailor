package com.vailor.dread.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.dread.DreadMod;
import com.vailor.dread.infrastructure.Snuffwick;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

final class SnuffwickRenderer extends MobRenderer<Snuffwick, SnuffwickRenderState, SnuffwickModel> {
	private static final Identifier TEXTURE = DreadMod.id("textures/entity/snuffwick.png");
	private static final RenderType EMBERS = RenderTypes.eyes(DreadMod.id("textures/entity/snuffwick_eyes.png"));
	/** The model is drawn large to have room for detail. */
	private static final float SIZE = 0.8F;
	private static final float TICKS_TO_DIE = 20;

	SnuffwickRenderer(EntityRendererProvider.Context context) {
		super(context, new SnuffwickModel(context.bakeLayer(SnuffwickModel.LAYER)), 0.35F);
		addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return EMBERS;
			}
		});
	}

	@Override
	public SnuffwickRenderState createRenderState() {
		return new SnuffwickRenderState();
	}

	@Override
	public void extractRenderState(Snuffwick entity, SnuffwickRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.draw = entity.draw(partialTicks);
		state.recoil = entity.recoil(partialTicks);
		state.strike = entity.getSwingAnimation(partialTicks);
		state.turned = entity.turned(partialTicks);
		// All of it is turned already.
		state.yRot = 0;
		state.xRot = 0;
	}

	/** It turns about its middle, with its feet to whatever it holds. Dying it melts where it hangs. */
	@Override
	protected void setupRotations(SnuffwickRenderState state, PoseStack poses, float bodyRot, float entityScale) {
		float middle = state.boundingBoxHeight / 2 / entityScale;
		poses.translate(0, middle, 0);
		poses.rotate(state.turned);
		poses.translate(0, -middle, 0);
		float melted = Math.min(1, state.deathTime / TICKS_TO_DIE);
		poses.scale(SIZE * (1 + 0.3F * melted), SIZE * (1 - 0.8F * melted), SIZE * (1 + 0.3F * melted));
	}

	/** Its limbs reach well beyond the box. */
	@Override
	protected AABB getBoundingBoxForCulling(Snuffwick entity, float partialTicks) {
		return super.getBoundingBoxForCulling(entity, partialTicks).inflate(0.7);
	}

	@Override
	public Identifier getTextureLocation(SnuffwickRenderState state) {
		return TEXTURE;
	}
}
