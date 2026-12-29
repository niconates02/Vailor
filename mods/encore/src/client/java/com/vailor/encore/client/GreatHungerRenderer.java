package com.vailor.encore.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.hunger.GreatHunger;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

final class GreatHungerRenderer extends MobRenderer<GreatHunger, GreatHungerRenderState, GreatHungerModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/great_hunger.png");
	private static final Identifier GROUND = EncoreMod.id("textures/entity/great_hunger_ground.png");
	/** The middle of the greys in that texture. */
	private static final int GREY = 240;
	private static final int FULL = 255;
	private static final int UNKNOWN = 0;
	private static final double OPEN_ABOVE = 1.2;

	private final ResourceManager resources;
	private final Map<Block, Integer> tops = new HashMap<>();

	GreatHungerRenderer(EntityRendererProvider.Context context) {
		super(context, new GreatHungerModel(context.bakeLayer(GreatHungerModel.LAYER)), 0.7F);
		resources = context.getResourceManager();
		addLayer(new Ground(this));
	}

	@Override
	public GreatHungerRenderState createRenderState() {
		return new GreatHungerRenderState();
	}

	@Override
	public void extractRenderState(GreatHunger hunger, GreatHungerRenderState state, float partialTicks) {
		super.extractRenderState(hunger, state, partialTicks);
		state.sunk = hunger.sunk(partialTicks);
		state.hidden = hunger.hidden(partialTicks);
		state.ground = state.hidden > 0 ? groundUnder(hunger) : -1;
		state.jaw = hunger.jaw(partialTicks);
	}

	private int groundUnder(GreatHunger hunger) {
		BlockPos below = hunger.blockPosition().below();
		var level = hunger.level();
		var block = level.getBlockState(below);
		int ground = tops.computeIfAbsent(block.getBlock(), this::middleOfTop);
		if (ground == UNKNOWN) {
			ground = ARGB.opaque(block.getMapColor(level, below).col);
		}
		return block.is(Blocks.GRASS_BLOCK) ? ARGB.multiply(ground, ARGB.opaque(level.getBiome(below).value().getGrassColor(below.getX(), below.getZ()))) : ground;
	}

	/** The mean colour of the picture on top of a block, so that it fits whatever pack is in use. */
	private int middleOfTop(Block block) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(block);
		for (String end : new String[] {"_top.png", ".png"}) {
			var picture = resources.getResource(id.withPath("textures/block/" + id.getPath() + end));
			if (picture.isEmpty()) {
				continue;
			}
			try (var in = picture.get().open(); NativeImage image = NativeImage.read(in)) {
				long red = 0;
				long green = 0;
				long blue = 0;
				int size = image.getWidth() * image.getHeight();
				for (int i = 0; i < size; i++) {
					int pixel = image.getPixel(i % image.getWidth(), i / image.getWidth());
					red += ARGB.red(pixel);
					green += ARGB.green(pixel);
					blue += ARGB.blue(pixel);
				}
				return ARGB.color((int) (red / size), (int) (green / size), (int) (blue / size));
			} catch (IOException e) {
				return UNKNOWN;
			}
		}
		return UNKNOWN;
	}

	/** A shadow would give it away. */
	@Override
	protected float getShadowRadius(GreatHungerRenderState state) {
		return super.getShadowRadius(state) * (1 - state.sunk);
	}

	@Override
	public Identifier getTextureLocation(GreatHungerRenderState state) {
		return TEXTURE;
	}

	@Override
	protected AABB getBoundingBoxForCulling(GreatHunger hunger, float partialTicks) {
		return super.getBoundingBoxForCulling(hunger, partialTicks).expandTowards(0, OPEN_ABOVE, 0);
	}

	/** The ground it lies in, over its lid. It fades as it comes out. */
	private static final class Ground extends RenderLayer<GreatHungerRenderState, GreatHungerModel> {
		Ground(GreatHungerRenderer renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, GreatHungerRenderState state, float yRot, float xRot) {
			if (state.hidden <= 0 || state.isInvisible) {
				return;
			}
			int colour = ARGB.color(Math.round(FULL * state.hidden), share(ARGB.red(state.ground)), share(ARGB.green(state.ground)), share(ARGB.blue(state.ground)));
			collector.order(1).submitModel(getParentModel(), state, pose, RenderTypes.entityTranslucentCull(GROUND), light,
					getOverlayCoords(state, 0), colour, null, state.outlineColor);
		}

		private static int share(int wanted) {
			return Math.min(FULL, wanted * FULL / GREY);
		}
	}
}
