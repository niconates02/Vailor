package com.vailor.harvest.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.harvest.infrastructure.cooking.StationBlockEntity;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Shows the food lying in a station, so you can see what is cooking without a menu. */
final class StationRenderer implements BlockEntityRenderer<StationBlockEntity, StationRenderer.State> {
	/** Food in rows across the station. Distances are in blocks from the middle of its floor. */
	record Layout(int perRow, float spacing, float height, float size) {
	}

	static final class State extends BlockEntityRenderState {
		final List<ItemStackRenderState> food = new ArrayList<>();
		float turn;
	}

	private final ItemModelResolver itemModels;
	private final Layout layout;

	StationRenderer(BlockEntityRendererProvider.Context context, Layout layout) {
		this.itemModels = context.itemModelResolver();
		this.layout = layout;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(StationBlockEntity station, State state, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(station, state, partialTicks, camera, breakProgress);
		state.turn = -station.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
		state.food.clear();
		for (int i = 0; i < station.items().size(); i++) {
			ItemStackRenderState food = new ItemStackRenderState();
			itemModels.updateForTopItem(food, station.items().get(i), ItemDisplayContext.FIXED, station.getLevel(), null,
					(int) station.getBlockPos().asLong() + i);
			state.food.add(food);
		}
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		int rows = Math.ceilDiv(state.food.size(), layout.perRow());
		for (int i = 0; i < state.food.size(); i++) {
			ItemStackRenderState food = state.food.get(i);
			if (food.isEmpty()) {
				continue;
			}
			float across = (i % layout.perRow() - (layout.perRow() - 1) / 2.0F) * layout.spacing();
			// The first row is nearest the front, where the eye is.
			float along = ((rows - 1) / 2.0F - i / layout.perRow()) * layout.spacing() * 1.4F;
			pose.pushPose();
			pose.translate(0.5F, layout.height(), 0.5F);
			pose.rotateDegrees(Axis.YP, state.turn);
			pose.translate(across, 0.0F, along);
			pose.rotateDegrees(Axis.XP, 90.0F);
			pose.scale(layout.size(), layout.size(), layout.size());
			food.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}
}
