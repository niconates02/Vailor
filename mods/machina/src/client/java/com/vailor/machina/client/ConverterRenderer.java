package com.vailor.machina.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.machina.domain.metal.Blow;
import com.vailor.machina.infrastructure.MachineBlock;
import com.vailor.machina.infrastructure.metal.ConverterBlockEntity;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the vessel as far over as it is tipped, with the melt in it: orange as pig iron, near white as steel, dull as soft iron. */
final class ConverterRenderer implements BlockEntityRenderer<ConverterBlockEntity, ConverterRenderer.State> {
	static final class State extends BlockEntityRenderState {
		private Direction facing = Direction.NORTH;
		private double turned;
		private float tilt;
		private boolean melt;
		private boolean hot;
		private float height;
		private int color;
	}

	private static final float ALL_THE_WAY = 118;
	/** From the shaft up to where the vessel hangs, in blocks. */
	private static final float PIVOT = 10.0F / 16;
	/** Within the model of the vessel, which hangs by its middle. */
	private static final float LOWEST_MELT = 14.6F / 16;
	private static final float DEEP = 5.0F / 16;
	/** The melt is drawn as wide as in a crucible, but the neck is narrower. */
	private static final float NECK = 0.7F;
	private static final int COLD = 0xFF6A5A52;
	private static final int[] PIG_IRON = {0xE8641A, 0xEC701C, 0xF07E22, 0xF48C28, 0xF89C30, 0xFCAC3A};
	private static final int STEEL = 0xFFF6C8;
	private static final int SOFT_IRON = 0xD8B49C;

	@Override
	public State createRenderState() {
		return new State();
	}

	/** The vessel hangs above the block that it belongs to. */
	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public void extractRenderState(ConverterBlockEntity converter, State state, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(converter, state, partialTicks, camera, breakProgress);
		state.facing = converter.getBlockState().getValue(MachineBlock.FACING);
		state.turned = converter.getLevel() == null ? 0 : converter.turning().motion().angleAt(converter.getLevel().getGameTime() + (double) partialTicks);
		state.tilt = (float) converter.tilt(partialTicks);
		state.melt = converter.charge() > 0;
		state.hot = converter.blown() > 0;
		state.height = LOWEST_MELT + DEEP * converter.charge() / ConverterBlockEntity.ROOM;
		state.color = !state.hot ? COLD : 0xFF000000 | switch (converter.stage()) {
			case PIG_IRON -> PIG_IRON[Math.clamp(Blow.signal(converter.blown()) - 1, 0, PIG_IRON.length - 1)];
			case STEEL -> STEEL;
			case SOFT_IRON -> SOFT_IRON;
		};
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.5F, 0.5F, 0.5F);
		for (Direction side : new Direction[] {state.facing.getClockWise(), state.facing.getCounterClockWise()}) {
			pose.pushPose();
			TurningRenderer.stand(pose, side);
			pose.rotateDegrees(Axis.YP, (float) (state.turned * side.getAxisDirection().getStep() % 360));
			TurningRenderer.draw(MovingModels.SHAFT_END, state, pose, collector);
			pose.popPose();
		}
		pose.translate(0, PIVOT, 0);
		pose.rotateDegrees(Axis.YP, (float) TurningRenderer.yaw(state.facing));
		pose.rotateDegrees(Axis.XP, -ALL_THE_WAY * state.tilt);
		TurningRenderer.draw(MovingModels.CONVERTER_VESSEL, state, pose, collector);
		if (state.melt) {
			pose.translate(-0.5F * NECK, state.height - 0.5F, -0.5F * NECK);
			pose.scale(NECK, 1, NECK);
			collector.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), MovingModels.MELT.parts(), new int[] {state.color},
					state.hot ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		}
		pose.popPose();
	}
}
