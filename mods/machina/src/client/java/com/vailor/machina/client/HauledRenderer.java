package com.vailor.machina.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.machina.infrastructure.HauledBlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws a block on a rope where it is right now. */
final class HauledRenderer implements BlockEntityRenderer<HauledBlockEntity, HauledRenderer.State> {
	static final class State extends BlockEntityRenderState {
		private @Nullable MovingBlockRenderState block;
		private double offset;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(HauledBlockEntity hauled, State state, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(hauled, state, partialTicks, camera, breakProgress);
		state.block = null;
		state.offset = hauled.offset(partialTicks);
		if (hauled.getLevel() instanceof ClientLevel level && !hauled.carried().isAir()) {
			MovingBlockRenderState block = new MovingBlockRenderState();
			block.randomSeedPos = hauled.getBlockPos();
			block.blockPos = hauled.getBlockPos();
			block.blockState = hauled.carried();
			block.biome = level.getBiome(hauled.getBlockPos());
			block.cardinalLighting = level.cardinalLighting();
			block.lightEngine = level.getLightEngine();
			state.block = block;
		}
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.block != null) {
			pose.pushPose();
			pose.translate(0, state.offset, 0);
			collector.submitMovingBlock(pose, state.block, 0);
			pose.popPose();
		}
	}

	/** As far as other things that move by themselves are drawn: a castle gate must not vanish. */
	@Override
	public int getViewDistance() {
		return 256;
	}
}
