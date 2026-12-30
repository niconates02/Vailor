package com.vailor.machina.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.machina.domain.metal.Metallurgy;
import com.vailor.machina.infrastructure.metal.PlatingBathBlock;
import com.vailor.machina.infrastructure.metal.PlatingBathBlockEntity;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the metal in the tub, and the gear on the hook: half in the metal while it takes its coat, above it when it has one. */
final class PlatingBathRenderer implements BlockEntityRenderer<PlatingBathBlockEntity, PlatingBathRenderer.State> {
	static final class State extends BlockEntityRenderState {
		private final ItemStackRenderState gear = new ItemStackRenderState();
		private float yaw;
		private int color;
		private boolean hot;
		private float surface;
		private float hangs;
	}

	private static final float FLOOR = 4F / 16;
	private static final float DEEP = 4.5F / 16;
	/** Where the middle of a piece is that hangs free, and of one that is dipped. */
	private static final float FREE = 17.2F / 16;
	private static final float DIPPED = 11.5F / 16;
	private static final float SIZE = 0.56F;
	private final ItemModelResolver items;

	PlatingBathRenderer(BlockEntityRendererProvider.Context context) {
		this.items = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PlatingBathBlockEntity bath, State state, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(bath, state, partialTicks, camera, breakProgress);
		int ingots = bath.getItem(PlatingBathBlockEntity.METAL).getCount();
		state.hot = bath.getBlockState().getValue(PlatingBathBlock.LIT);
		state.color = 0xFF000000 | bath.plating().map(p -> Metallurgy.SHADES.get(p.id()).get(state.hot ? 4 : 3)).orElse(0);
		state.surface = ingots == 0 ? 0 : FLOOR + DEEP * ingots / PlatingBathBlockEntity.ROOM;
		state.yaw = bath.getBlockState().getValue(PlatingBathBlock.FACING).toYRot();
		ItemStack done = bath.getItem(PlatingBathBlockEntity.DONE);
		ItemStack gear = done.isEmpty() ? bath.getItem(PlatingBathBlockEntity.GEAR) : done;
		boolean working = done.isEmpty() && state.hot;
		double time = bath.getLevel() == null ? 0 : bath.getLevel().getGameTime() % 24000 + partialTicks;
		state.hangs = working ? DIPPED + 0.05F * (float) Math.sin(time * 0.12) : FREE;
		items.updateForTopItem(state.gear, gear, ItemDisplayContext.FIXED, bath.getLevel(), null, 0);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.5F, 0, 0.5F);
		pose.rotateDegrees(Axis.YP, 180 - state.yaw);
		if (state.surface > 0) {
			pose.pushPose();
			pose.scale(11F / 8, 1, 9F / 8);
			pose.translate(-0.5F, state.surface, -0.5F);
			collector.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), MovingModels.MELT.parts(), new int[] {state.color},
					state.hot ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		if (!state.gear.isEmpty()) {
			pose.translate(0, state.hangs, 0);
			pose.scale(SIZE, SIZE, SIZE);
			state.gear.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		}
		pose.popPose();
	}
}
