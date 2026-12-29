package com.vailor.machina.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.machina.domain.belt.Bed;
import com.vailor.machina.infrastructure.BeltBlock;
import com.vailor.machina.infrastructure.BeltBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the slats that show a belt running, the ends of its shaft and the items that ride on it. */
final class BeltRenderer implements BlockEntityRenderer<BeltBlockEntity, BeltRenderer.State> {
	/** One item and how far along the belt it is. */
	private record Load(ItemStackRenderState item, double place) {
	}

	static final class State extends BlockEntityRenderState {
		private final List<Load> loads = new ArrayList<>();
		private Direction facing = Direction.NORTH;
		private boolean rising;
		private double angle;
	}

	/** The slats look the same again after this many blocks. */
	private static final double SLATS_APART = 0.25;
	private static final float TOP = 11.5F / 16;
	private static final float ITEM_SIZE = 0.45F;
	private final ItemModelResolver items;

	BeltRenderer(BlockEntityRendererProvider.Context context) {
		this.items = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(BeltBlockEntity belt, State state, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(belt, state, partialTicks, camera, breakProgress);
		BlockState block = belt.getBlockState();
		state.facing = block.getValue(BeltBlock.FACING);
		state.rising = block.getValue(BeltBlock.RISING);
		state.loads.clear();
		state.angle = 0;
		if (belt.getLevel() == null) {
			return;
		}
		state.angle = belt.turning().motion().angleAt(belt.getLevel().getGameTime() + (double) partialTicks);
		int seed = (int) belt.getBlockPos().asLong();
		for (Bed.Rider<ItemStack> rider : belt.bed().riders()) {
			ItemStackRenderState item = new ItemStackRenderState();
			items.updateForTopItem(item, rider.load(), ItemDisplayContext.FIXED, belt.getLevel(), null, seed);
			state.loads.add(new Load(item, rider.place(partialTicks)));
		}
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		Direction side = state.facing.getClockWise();
		for (Direction out : new Direction[] {side, side.getOpposite()}) {
			pose.pushPose();
			pose.translate(0.5F, 0.5F, 0.5F);
			TurningRenderer.stand(pose, out);
			pose.rotateDegrees(Axis.YP, (float) (state.angle * out.getAxisDirection().getStep() % 360));
			TurningRenderer.draw(MovingModels.SHAFT_END, state, pose, collector);
			pose.popPose();
		}

		pose.pushPose();
		pose.translate(0.5F, 0.5F, 0.5F);
		pose.rotateDegrees(Axis.YP, (float) TurningRenderer.yaw(state.facing));
		slats(state, pose, collector);
		for (Load load : state.loads) {
			pose.pushPose();
			// The front is north, which is towards 0.
			pose.translate(0, TOP - 0.5 + (state.rising ? load.place : 0), 0.5 - load.place);
			if (state.rising) {
				pose.rotateDegrees(Axis.XP, 45);
			}
			// Blocks stand on the belt, flat things lie on it.
			pose.translate(0, load.item.usesBlockLight() ? ITEM_SIZE / 4 : ITEM_SIZE / 32, 0);
			pose.rotateDegrees(Axis.XP, 90);
			pose.scale(ITEM_SIZE, ITEM_SIZE, ITEM_SIZE);
			load.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		pose.popPose();
	}

	/** The slats go round with the shaft, so they follow from its angle like everything else that turns. */
	private static void slats(State state, PoseStack pose, SubmitNodeCollector collector) {
		boolean along = state.facing == Direction.SOUTH || state.facing == Direction.WEST;
		double gone = state.angle / 360 * Bed.BLOCKS_PER_TURN * (along ? 1 : -1);
		double offset = SLATS_APART - (gone - Math.floor(gone / SLATS_APART) * SLATS_APART);
		pose.pushPose();
		if (state.rising) {
			pose.translate(0, 11.0F / 16, 0);
			pose.rotateDegrees(Axis.XP, 45);
			pose.translate(0, -3.0F / 16, 0);
			pose.scale(1, 1, (float) Math.sqrt(2));
		}
		pose.translate(0, 0, offset);
		TurningRenderer.draw(MovingModels.BELT_SLATS, state, pose, collector);
		pose.popPose();
	}
}
