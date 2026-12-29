package com.vailor.machina.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.machina.domain.lift.Haul;
import com.vailor.machina.infrastructure.HauledBlockEntity;
import com.vailor.machina.infrastructure.WindlassBlock;
import com.vailor.machina.infrastructure.WindlassBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Draws the drum, the ends of its shaft and the rope down to whatever hangs on it. */
final class WindlassRenderer implements BlockEntityRenderer<WindlassBlockEntity, WindlassRenderer.State> {
	static final class State extends BlockEntityRenderState {
		private Direction out = Direction.EAST;
		private double angle;
		private double rope;
	}

	/** The end of rope that shows when nothing hangs on it, from the middle of the drum. */
	private static final double LOOSE = 0.7;

	@Override
	public State createRenderState() {
		return new State();
	}

	/** The rope leaves the block. */
	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public void extractRenderState(WindlassBlockEntity windlass, State state, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(windlass, state, partialTicks, camera, breakProgress);
		state.out = Direction.get(Direction.AxisDirection.POSITIVE, windlass.getBlockState().getValue(WindlassBlock.AXIS));
		state.angle = 0;
		state.rope = LOOSE;
		Level level = windlass.getLevel();
		if (level != null) {
			state.angle = windlass.turning().motion().angleAt(level.getGameTime() + (double) partialTicks);
			if (windlass.holds()) {
				state.rope = ropeTo(level, windlass.getBlockPos(), partialTicks);
			}
		}
	}

	/** From the middle of the drum to the top of the first block under it, moving or not. */
	private static double ropeTo(Level level, BlockPos drum, float partialTicks) {
		for (int down = 1; down <= Haul.ROPE + 1; down++) {
			BlockPos pos = drum.below(down);
			BlockState block = level.getBlockState(pos);
			if (block.isAir()) {
				continue;
			}
			double offset = 0;
			if (level.getBlockEntity(pos) instanceof HauledBlockEntity hauled) {
				offset = hauled.offset(partialTicks);
				block = hauled.carried();
			}
			VoxelShape shape = block.getShape(level, pos);
			return down + 0.5 - offset - (shape.isEmpty() ? 1 : shape.max(Direction.Axis.Y));
		}
		return LOOSE;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.5F, 0.5F, 0.5F);
		for (Direction out : new Direction[] {state.out, state.out.getOpposite()}) {
			pose.pushPose();
			TurningRenderer.stand(pose, out);
			pose.rotateDegrees(Axis.YP, (float) (state.angle * out.getAxisDirection().getStep() % 360));
			TurningRenderer.draw(MovingModels.SHAFT_END, state, pose, collector);
			if (out == state.out) {
				TurningRenderer.draw(MovingModels.WINDLASS_DRUM, state, pose, collector);
			}
			pose.popPose();
		}
		// Whole lengths from the load up, so that the rope is seen to run onto the drum.
		for (double left = state.rope, down = 0; left > 0; left -= 1, down += 1) {
			double length = Math.min(1, left);
			pose.pushPose();
			pose.translate(0, -state.rope + down + length / 2, 0);
			pose.scale(1, (float) length, 1);
			TurningRenderer.draw(MovingModels.ROPE, state, pose, collector);
			pose.popPose();
		}
		pose.popPose();
	}
}
