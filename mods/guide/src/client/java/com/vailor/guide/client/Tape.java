package com.vailor.guide.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Takes what a creature would draw and notes where the corners of it are, instead of drawing it. */
final class Tape implements SubmitNodeCollector {
	private final List<Vector3f> points = new ArrayList<>();

	List<Vector3f> points() {
		return points;
	}

	@Override
	public OrderedSubmitNodeCollector order(int order) {
		return this;
	}

	@Override
	public <S> void submitModel(Model<? super S> model, S state, PoseStack pose, RenderType type, int light, int overlay, int tint,
			@Nullable UvMapping uv, int outline) {
		model.setupAnim(state);
		ModelPart root = model.root();
		root.visit(pose, (at, path, index, cube) -> {
			if (!isDrawn(root, path)) {
				return;
			}
			for (ModelPart.Polygon side : cube.polygons) {
				for (ModelPart.Vertex corner : side.vertices()) {
					points.add(at.pose().transformPosition(corner.worldX(), corner.worldY(), corner.worldZ(), new Vector3f()));
				}
			}
		});
	}

	/** A part is hidden with everything that hangs on it, or on its own. */
	private static boolean isDrawn(ModelPart root, String path) {
		ModelPart part = root;
		for (String name : path.split("/")) {
			if (!part.visible) {
				return false;
			}
			if (!name.isEmpty()) {
				part = part.getChild(name);
			}
		}
		return part.visible && !part.skipDraw;
	}

	private void block(PoseStack pose, float from, float to) {
		for (int corner = 0; corner < 8; corner++) {
			points.add(pose.last().pose().transformPosition((corner & 1) == 0 ? from : to, (corner & 2) == 0 ? from : to, (corner & 4) == 0 ? from : to, new Vector3f()));
		}
	}

	@Override
	public void submitMovingBlock(PoseStack pose, MovingBlockRenderState block, int outline) {
		block(pose, 0, 1);
	}

	@Override
	public void submitBlockModel(PoseStack pose, RenderType type, List<BlockStateModelPart> parts, int[] tints, int light, int overlay, int outline) {
		block(pose, 0, 1);
	}

	@Override
	public void submitItem(PoseStack pose, ItemDisplayContext context, int light, int overlay, int outline, int[] tints, ItemQuads quads,
			ItemStackRenderState.FoilType foil) {
		block(pose, 0, 1);
	}

	// The rest has no body, or is never seen in a book.

	@Override
	public void submitShadow(PoseStack pose, float radius, List<EntityRenderState.ShadowPiece> pieces) {
	}

	@Override
	public void submitNameTag(PoseStack pose, @Nullable Vec3 at, int offset, Component name, boolean seeThrough, int light, CameraRenderState camera) {
	}

	@Override
	public void submitText(PoseStack pose, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode, int light, int color,
			int background, int outline) {
	}

	@Override
	public void submitTextBackground(PoseStack pose, float x0, float y0, float x1, float y1, int color, Font.DisplayMode mode, int light) {
	}

	@Override
	public void submitFlame(PoseStack pose, EntityRenderState state, Quaternionf rotation) {
	}

	@Override
	public void submitLeash(PoseStack pose, EntityRenderState.LeashState leash) {
	}

	@Override
	public <S> void submitCrumblingOverlay(Model<? super S> model, S state, PoseStack pose, RenderType type, int light, int overlay, int tint,
			ModelFeatureRenderer.CrumblingOverlay crumbling) {
	}

	@Override
	public void submitBreakingBlockModel(PoseStack pose, List<BlockStateModelPart> parts, int progress, boolean translucent) {
	}

	@Override
	public void submitShapeOutline(PoseStack pose, VoxelShape shape, RenderType type, int color, float width, boolean afterTerrain) {
	}

	@Override
	public void submitCustomGeometry(PoseStack pose, RenderType type, CustomGeometryRenderer geometry) {
	}

	@Override
	public void submitQuadParticleGroup(QuadParticleRenderState particles) {
	}

	@Override
	public void submitGizmoPrimitives(DrawableGizmoPrimitives.Group group, CameraRenderState camera, boolean onTop) {
	}
}
