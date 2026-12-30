package com.vailor.machina.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.machina.infrastructure.metal.CrucibleBlockEntity;
import java.util.ArrayList;
import java.util.List;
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

/** Draws the melt in the color of its metal, brighter the hotter it is, and the pieces that wait on it. */
final class CrucibleRenderer implements BlockEntityRenderer<CrucibleBlockEntity, CrucibleRenderer.State> {
	static final class State extends BlockEntityRenderState {
		private final List<ItemStackRenderState> pieces = new ArrayList<>();
		private boolean melt;
		private boolean liquid;
		private int color;
		private float height;
		private int seed;
	}

	private static final int MOST_PIECES_SHOWN = 6;
	private static final float FLOOR = 3.2F / 16;
	private static final float DEEP = 9.3F / 16;
	private static final float PIECE_SIZE = 0.36F;
	/** The color that hot metal takes on. */
	private static final int GLOW = 0xFF7A1C;
	private final ItemModelResolver items;

	CrucibleRenderer(BlockEntityRendererProvider.Context context) {
		this.items = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CrucibleBlockEntity crucible, State state, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(crucible, state, partialTicks, camera, breakProgress);
		int grains = crucible.melt().total();
		state.melt = grains > 0;
		state.liquid = crucible.isLiquid();
		state.color = color(crucible.meltColor(), state.liquid, crucible.degrees());
		state.height = FLOOR + DEEP * grains / CrucibleBlockEntity.ROOM;
		state.seed = (int) crucible.getBlockPos().asLong();
		state.pieces.clear();
		for (int slot = 0; slot < CrucibleBlockEntity.PIECES && state.pieces.size() < MOST_PIECES_SHOWN; slot++) {
			ItemStack piece = crucible.getItem(slot);
			if (!piece.isEmpty()) {
				ItemStackRenderState item = new ItemStackRenderState();
				items.updateForTopItem(item, piece, ItemDisplayContext.FIXED, crucible.getLevel(), null, state.seed + slot);
				state.pieces.add(item);
			}
		}
	}

	/** Set metal is dull. Liquid metal glows, up to half, so that one can still tell bronze from silver. */
	private static int color(int metal, boolean liquid, int degrees) {
		float glow = liquid ? Math.clamp((degrees - 200) / 2400F, 0.1F, 0.45F) : 0;
		float dull = liquid ? 1.08F : 0.8F;
		int color = 0xFF;
		for (int shift = 16; shift >= 0; shift -= 8) {
			float one = (metal >> shift & 255) * (1 - glow) + (GLOW >> shift & 255) * glow;
			color = color << 8 | Math.min(255, Math.round(one * dull));
		}
		return color;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.melt) {
			pose.pushPose();
			pose.translate(0, state.height, 0);
			collector.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), MovingModels.MELT.parts(), new int[] {state.color},
					state.liquid ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		for (int i = 0; i < state.pieces.size(); i++) {
			ItemStackRenderState item = state.pieces.get(i);
			pose.pushPose();
			// Thrown in anyhow, each a little higher than the last, but always the same way.
			pose.translate(0.5F + 0.1F * (i % 2 == 0 ? -1 : 1), state.height + 0.02F + 0.035F * i, 0.5F + 0.09F * (i % 4 < 2 ? -1 : 1));
			pose.rotateDegrees(Axis.YP, (state.seed * 31 + i * 137) % 360);
			pose.rotateDegrees(Axis.XP, item.usesBlockLight() ? 0 : 82);
			pose.scale(PIECE_SIZE, PIECE_SIZE, PIECE_SIZE);
			item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}
}
