package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.golem.TuffGolem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;

final class TuffGolemRenderer extends MobRenderer<TuffGolem, TuffGolemRenderState, TuffGolemModel> {
	private static final Identifier STONE = EncoreMod.id("textures/entity/tuff_golem.png");
	private static final Identifier CLOAK = EncoreMod.id("textures/entity/tuff_golem_cloak.png");
	private static final double TREASURE_ABOVE = 0.75;

	/** Close to the wool of each colour, but a little stronger: a cloak has to be read from across a field. */
	private static final Map<DyeColor, Integer> COLOURS = new EnumMap<>(Map.ofEntries(
			Map.entry(DyeColor.WHITE, 0xFFF4F6F6), Map.entry(DyeColor.ORANGE, 0xFFF88A1E), Map.entry(DyeColor.MAGENTA, 0xFFCB4FC0),
			Map.entry(DyeColor.LIGHT_BLUE, 0xFF45BCE8), Map.entry(DyeColor.YELLOW, 0xFFFFD530), Map.entry(DyeColor.LIME, 0xFF84CF1F),
			Map.entry(DyeColor.PINK, 0xFFF79BB8), Map.entry(DyeColor.GRAY, 0xFF4C5358), Map.entry(DyeColor.LIGHT_GRAY, 0xFFA6A69E),
			Map.entry(DyeColor.CYAN, 0xFF169CA0), Map.entry(DyeColor.PURPLE, 0xFF8A35C0), Map.entry(DyeColor.BLUE, 0xFF3C48B8),
			Map.entry(DyeColor.BROWN, 0xFF875430), Map.entry(DyeColor.GREEN, 0xFF5F7E1C), Map.entry(DyeColor.RED, 0xFFC02E27),
			Map.entry(DyeColor.BLACK, 0xFF25252C)));

	private final ItemModelResolver items;

	TuffGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new TuffGolemModel(context.bakeLayer(TuffGolemModel.LAYER)), 0.4F);
		items = context.getItemModelResolver();
		addLayer(new Cloak(this, new TuffGolemModel(context.bakeLayer(TuffGolemModel.CLOAK_LAYER))));
		addLayer(new Treasure(this));
	}

	@Override
	public TuffGolemRenderState createRenderState() {
		return new TuffGolemRenderState();
	}

	@Override
	public void extractRenderState(TuffGolem golem, TuffGolemRenderState state, float partialTicks) {
		super.extractRenderState(golem, state, partialTicks);
		state.awake = golem.awake(partialTicks);
		state.lift = golem.lift(partialTicks);
		state.cloak = COLOURS.getOrDefault(golem.cloak(), -1);
		items.updateForLiving(state.treasure, golem.getMainHandItem(), ItemDisplayContext.FIXED, golem);
		state.showsBlock = state.treasure.usesBlockLight();
	}

	@Override
	public Identifier getTextureLocation(TuffGolemRenderState state) {
		return STONE;
	}

	@Override
	protected AABB getBoundingBoxForCulling(TuffGolem golem, float partialTicks) {
		return super.getBoundingBoxForCulling(golem, partialTicks).inflate(0.3).expandTowards(0, TREASURE_ABOVE, 0);
	}

	private static final class Cloak extends RenderLayer<TuffGolemRenderState, TuffGolemModel> {
		private final TuffGolemModel cloak;

		Cloak(TuffGolemRenderer renderer, TuffGolemModel cloak) {
			super(renderer);
			this.cloak = cloak;
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, TuffGolemRenderState state, float yRot, float xRot) {
			coloredCutoutModelCopyLayerRender(cloak, CLOAK, pose, collector, light, state, state.cloak, 1);
		}
	}

	private static final class Treasure extends RenderLayer<TuffGolemRenderState, TuffGolemModel> {
		private static final float FLAT = 0.62F;
		private static final float BLOCK = 0.95F;

		Treasure(TuffGolemRenderer renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, TuffGolemRenderState state, float yRot, float xRot) {
			if (state.treasure.isEmpty()) {
				return;
			}
			pose.pushPose();
			getParentModel().toTreasure(pose, state);
			pose.rotateDegrees(Axis.YP, 180);
			float size = state.showsBlock ? BLOCK : FLAT;
			pose.scale(size, size, size);
			state.treasure.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
			pose.popPose();
		}
	}
}
