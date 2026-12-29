package com.vailor.wilds.client.plants;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.plants.infrastructure.Tumbleweed;
import com.vailor.wilds.plants.infrastructure.WildsPlants;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import org.joml.Quaternionf;

/** Draws the tumbleweed block, turned about the axis across its path. */
public final class TumbleweedRenderer extends EntityRenderer<Tumbleweed, TumbleweedRenderState> {
	/** Middle of the block model, which is 12 pixels tall. */
	private static final float CENTRE = 0.375F;

	public TumbleweedRenderer(EntityRendererProvider.Context context) {
		super(context);
		shadowRadius = 0.35F;
	}

	@Override
	public TumbleweedRenderState createRenderState() {
		return new TumbleweedRenderState();
	}

	@Override
	public void extractRenderState(Tumbleweed tumbleweed, TumbleweedRenderState state, float partialTick) {
		super.extractRenderState(tumbleweed, state, partialTick);
		BlockPos pos = BlockPos.containing(tumbleweed.getX(), tumbleweed.getBoundingBox().maxY, tumbleweed.getZ());
		state.roll = tumbleweed.roll(partialTick);
		state.heading = tumbleweed.heading();
		state.movingBlockRenderState.randomSeedPos = BlockPos.ZERO;
		state.movingBlockRenderState.blockPos = pos;
		state.movingBlockRenderState.blockState = WildsPlants.TUMBLEWEED.defaultBlockState();
		if (tumbleweed.level() instanceof ClientLevel level) {
			state.movingBlockRenderState.biome = level.getBiome(pos);
			state.movingBlockRenderState.cardinalLighting = level.cardinalLighting();
			state.movingBlockRenderState.lightEngine = level.getLightEngine();
		}
	}

	@Override
	public void submit(TumbleweedRenderState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, CENTRE, 0);
		// Rolling towards +X turns about -Z, and towards +Z about +X.
		pose.rotate(new Quaternionf().rotationAxis(state.roll, (float) state.heading.z, 0, (float) -state.heading.x));
		pose.translate(-0.5, -CENTRE, -0.5);
		nodes.submitMovingBlock(pose, state.movingBlockRenderState, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, nodes, camera);
	}
}
