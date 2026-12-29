package com.vailor.arcana.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.arcana.infrastructure.block.OfferingPedestalBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Shows the offering lying flat on its pedestal, like something set down with care. */
final class OfferingPedestalRenderer
		implements BlockEntityRenderer<OfferingPedestalBlockEntity, OfferingPedestalRenderer.State> {
	static final class State extends BlockEntityRenderState {
		final ItemStackRenderState offering = new ItemStackRenderState();
	}

	private final ItemModelResolver itemModels;

	OfferingPedestalRenderer(BlockEntityRendererProvider.Context context) {
		itemModels = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(OfferingPedestalBlockEntity pedestal, State state, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(pedestal, state, partialTicks, camera, breakProgress);
		itemModels.updateForTopItem(state.offering, pedestal.offering(), ItemDisplayContext.FIXED, pedestal.getLevel(), null,
				(int) pedestal.getBlockPos().asLong());
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.offering.isEmpty()) {
			return;
		}
		pose.pushPose();
		pose.translate(0.5F, 0.94F, 0.5F);
		pose.rotateDegrees(Axis.XP, 90.0F);
		pose.scale(0.5F, 0.5F, 0.5F);
		state.offering.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}
}
