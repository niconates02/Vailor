package com.vailor.dread.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.dread.DreadMod;
import com.vailor.dread.infrastructure.Cortege;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

final class CortegeRenderer extends MobRenderer<Cortege, CortegeRenderState, CortegeModel> {
	private static final Identifier TEXTURE = DreadMod.id("textures/entity/cortege.png");
	private static final RenderType LANTERN = RenderTypes.eyes(DreadMod.id("textures/entity/cortege_eyes.png"));

	CortegeRenderer(EntityRendererProvider.Context context) {
		super(context, new CortegeModel(context.bakeLayer(CortegeModel.LAYER)), 0.35F);
		addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return LANTERN;
			}
		});
	}

	@Override
	public CortegeRenderState createRenderState() {
		return new CortegeRenderState();
	}

	@Override
	public void extractRenderState(Cortege entity, CortegeRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.turned = entity.turned(partialTicks);
		state.reach = entity.getSwingAnimation(partialTicks);
		// Each is always the same one, for everybody who sees it.
		long who = entity.getUUID().getLeastSignificantBits();
		state.stoop = (who & 255) / 255F;
		state.lean = (who >> 8 & 255) / 127.5F - 1;
		state.size = 0.86F + 0.22F * (who >> 16 & 255) / 255F;
	}

	@Override
	protected void scale(CortegeRenderState state, PoseStack poses) {
		poses.scale(state.size, state.size, state.size);
	}

	/** The pole and the lantern reach well beyond the box. */
	@Override
	protected AABB getBoundingBoxForCulling(Cortege entity, float partialTicks) {
		return super.getBoundingBoxForCulling(entity, partialTicks).inflate(1);
	}

	@Override
	public Identifier getTextureLocation(CortegeRenderState state) {
		return TEXTURE;
	}
}
