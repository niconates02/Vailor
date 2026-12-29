package com.vailor.guide.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vailor.guide.domain.Plan;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/** Draws the blocks of a plan as they stand in the world, all in one picture, so that they hide each other rightly. */
final class PlanPicture extends PictureInPictureRenderer<PlanPicture.State> {
	private static final BlockDisplayContext CONTEXT = BlockDisplayContext.create();
	private static final int BRIGHT = LightCoordsUtil.pack(15, 15);
	/** What stood there before the last step steps back a little. */
	private static final int DIM = LightCoordsUtil.pack(9, 0);
	private static final int WATER_COLOR = 0xD03F76E4;
	private static final float WATER_HEIGHT = 14 / 16F;

	/** One block, ready to draw. The parts of a machine that turn are drawn by its block entity. */
	record Part(Plan.Block block, BlockModelRenderState model, @Nullable BlockEntityRenderState moving, @Nullable TextureAtlasSprite water) {
	}

	record State(List<Part> parts, View view, int x0, int y0, int x1, int y1, @Nullable ScreenRectangle scissorArea,
			@Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {
		State(List<Part> parts, View view, int x0, int y0, int x1, int y1, @Nullable ScreenRectangle scissorArea) {
			this(parts, view, x0, y0, x1, y1, scissorArea, PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea));
		}

		@Override
		public float scale() {
			return view.scale();
		}
	}

	/** @param states what the blocks' states are called, already read, in the same order */
	static List<Part> parts(List<Plan.Block> blocks, List<BlockState> states, Level level) {
		Minecraft minecraft = Minecraft.getInstance();
		BlockModelResolver models = new BlockModelResolver(minecraft.getModelManager());
		List<Part> parts = new ArrayList<>();
		for (int i = 0; i < blocks.size(); i++) {
			Plan.Block block = blocks.get(i);
			BlockState state = states.get(i);
			BlockModelRenderState model = new BlockModelRenderState();
			TextureAtlasSprite water = null;
			if (state.getFluidState().isEmpty()) {
				models.update(model, state, CONTEXT);
			} else {
				water = minecraft.getModelManager().getFluidStateModelSet().get(state.getFluidState()).stillMaterial().sprite();
			}
			parts.add(new Part(block, model, moving(minecraft, block, state, level), water));
		}
		return parts;
	}

	private static @Nullable BlockEntityRenderState moving(Minecraft minecraft, Plan.Block block, BlockState state, Level level) {
		BlockEntity entity = state.getBlock() instanceof EntityBlock maker
				? maker.newBlockEntity(new BlockPos(block.east(), block.up(), block.south()), state) : null;
		if (entity == null) {
			return null;
		}
		entity.setLevel(level);
		BlockEntityRenderer<BlockEntity, BlockEntityRenderState> renderer = minecraft.getBlockEntityRenderDispatcher().getRenderer(entity);
		if (renderer == null) {
			return null;
		}
		BlockEntityRenderState drawn = renderer.createRenderState();
		renderer.extractRenderState(entity, drawn, 0, Vec3.ZERO, null);
		drawn.lightCoords = light(block);
		return drawn;
	}

	private static int light(Plan.Block block) {
		return block.fresh() ? BRIGHT : DIM;
	}

	@Override
	public Class<State> getRenderStateClass() {
		return State.class;
	}

	@Override
	protected String getTextureLabel() {
		return "building plan";
	}

	@Override
	protected float getTranslateY(int height, int guiScale) {
		return height / 2F;
	}

	@Override
	protected void renderToTexture(State state, PoseStack pose, SubmitNodeCollector collector) {
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_3D);
		View view = state.view();
		pose.rotate(new Quaternionf().rotateZ((float) Math.PI).rotateX((float) Math.toRadians(-view.pitch()))
				.rotateY((float) Math.toRadians(180 + view.yaw())));
		pose.translate(-view.east(), -view.up(), -view.south());
		Set<BlockPos> filled = new HashSet<>();
		state.parts().forEach(part -> filled.add(at(part.block())));
		CameraRenderState camera = new CameraRenderState();
		for (Part part : state.parts()) {
			Plan.Block block = part.block();
			pose.pushPose();
			pose.translate(block.east(), block.up(), block.south());
			if (part.water() != null) {
				water(part, filled, pose, collector);
			} else {
				part.model().submit(pose, collector, light(block), OverlayTexture.NO_OVERLAY, 0);
			}
			if (part.moving() != null) {
				minecraft.getBlockEntityRenderDispatcher().submit(part.moving(), pose, collector, camera);
			}
			pose.popPose();
		}
	}

	private static BlockPos at(Plan.Block block) {
		return new BlockPos(block.east(), block.up(), block.south());
	}

	/** Only the sides that a reader can see: above, in front, and to the west. */
	private static void water(Part part, Set<BlockPos> filled, PoseStack pose, SubmitNodeCollector collector) {
		TextureAtlasSprite sprite = part.water();
		int light = light(part.block());
		boolean front = !filled.contains(at(part.block()).relative(Direction.SOUTH));
		boolean west = !filled.contains(at(part.block()).relative(Direction.WEST));
		collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS), (last, buffer) -> {
			float top = WATER_HEIGHT;
			side(last, buffer, sprite, light, Direction.UP, new float[][] {{0, top, 1}, {1, top, 1}, {1, top, 0}, {0, top, 0}});
			if (front) {
				side(last, buffer, sprite, light, Direction.SOUTH, new float[][] {{0, 0, 1}, {1, 0, 1}, {1, top, 1}, {0, top, 1}});
			}
			if (west) {
				side(last, buffer, sprite, light, Direction.WEST, new float[][] {{0, 0, 0}, {0, 0, 1}, {0, top, 1}, {0, top, 0}});
			}
		});
	}

	private static void side(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, int light, Direction out, float[][] corners) {
		float[][] uv = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};
		for (int i = 0; i < 4; i++) {
			buffer.addVertex(pose, corners[i][0], corners[i][1], corners[i][2]).setColor(WATER_COLOR)
					.setUv(sprite.getU(uv[i][0]), sprite.getV(uv[i][1])).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
					.setNormal(pose, out.getStepX(), out.getStepY(), out.getStepZ());
		}
	}
}
