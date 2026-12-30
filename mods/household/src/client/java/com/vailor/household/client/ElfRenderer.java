package com.vailor.household.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.household.HouseholdMod;
import com.vailor.household.domain.elf.Looks;
import com.vailor.household.infrastructure.elf.Elf;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

final class ElfRenderer extends MobRenderer<Elf, ElfRenderState, ElfModel> {
	private static final double HEARD_WITHIN = 9;
	private static final int LETTERS_PER_LINE = 32;
	private static final float LINE_HEIGHT = 0.26F;

	private static final BlockDisplayContext IN_HAND = BlockDisplayContext.create();

	private final ItemModelResolver items;
	private final BlockModelResolver blocks;

	ElfRenderer(EntityRendererProvider.Context context) {
		super(context, new ElfModel(context.bakeLayer(ElfModel.LAYER)), 0.25F);
		items = context.getItemModelResolver();
		blocks = context.getBlockModelResolver();
		addLayer(new Eyes(this));
		addLayer(new Cloth(this, new ElfModel(context.bakeLayer(ElfModel.CLOTH_LAYER))));
		addLayer(new Hair(this, new ElfModel(context.bakeLayer(ElfModel.HAIR_LAYER))));
		addLayer(new Extra(this, new ShacklesModel(context.bakeLayer(ElfModel.SHACKLES_LAYER)), "shackles", state -> state.shackles));
		addLayer(new Extra(this, new ElfModel(context.bakeLayer(ElfModel.PACK_LAYER)), "pack", state -> state.pack));
		addLayer(new Burden(this));
		addLayer(new Light(this));
	}

	static Identifier texture(String part, Enum<?> which) {
		return HouseholdMod.id("textures/entity/elf/" + part + "_" + which.name().toLowerCase(Locale.ROOT) + ".png");
	}

	@Override
	public ElfRenderState createRenderState() {
		return new ElfRenderState();
	}

	@Override
	public void extractRenderState(Elf elf, ElfRenderState state, float partialTicks) {
		super.extractRenderState(elf, state, partialTicks);
		state.looks = elf.looks();
		state.mood = elf.mood();
		state.asleep = elf.isAsleep();
		state.outdoors = !elf.wearsShackles() && !elf.isSitting();
		state.shackles = elf.wearsShackles();
		state.sitting = elf.isSitting();
		state.pack = elf.hasPack() && !elf.isAsleep();
		state.gathering = elf.isGathering();
		items.updateForLiving(state.load, state.asleep ? ItemStack.EMPTY : elf.shown(), ItemDisplayContext.FIXED, elf);
		state.loadIsBlock = state.load.usesBlockLight();
		if (elf.lantern().getItem() instanceof BlockItem lantern && !state.asleep) {
			blocks.update(state.lantern, lantern.getBlock().defaultBlockState().trySetValue(BlockStateProperties.HANGING, !state.sitting), IN_HAND);
		} else {
			state.lantern.clear();
		}
		state.speech = state.distanceToCameraSq > HEARD_WITHIN * HEARD_WITHIN ? List.of() : elf.speech().map(text -> wrap(text.getString())).orElse(List.of());
		if (!state.speech.isEmpty() && state.nameTagAttachment == null) {
			state.nameTagAttachment = elf.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, elf.getYRot(partialTicks));
		}
	}

	private static List<Component> wrap(String text) {
		var lines = new ArrayList<Component>();
		var line = new StringBuilder();
		for (String word : text.split(" ")) {
			if (!line.isEmpty() && line.length() + word.length() >= LETTERS_PER_LINE) {
				lines.add(Component.literal(line.toString()));
				line.setLength(0);
			}
			line.append(line.isEmpty() ? "" : " ").append(word);
		}
		lines.add(Component.literal(line.toString()));
		return lines;
	}

	@Override
	public Identifier getTextureLocation(ElfRenderState state) {
		return texture("skin", state.looks.skin());
	}

	/** What it says stands over its head, the last line lowest, and its name below that if it shows. */
	@Override
	protected void submitNameDisplay(ElfRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submitNameDisplay(state, pose, collector, camera);
		Vec3 above = state.nameTagAttachment;
		if (above == null) {
			return;
		}
		int lines = state.speech.size() + (state.nameTag == null ? 0 : 1);
		for (Component line : state.speech) {
			lines--;
			collector.submitNameTag(pose, above.add(0, lines * LINE_HEIGHT, 0), 0, line, true, state.lightCoords, camera);
		}
	}

	/** Only the eyes themselves. Closed ones are painted on the skin. */
	private static final class Eyes extends RenderLayer<ElfRenderState, ElfModel> {
		private static final int BLINKS_EVERY = 90;
		private static final int BLINK = 4;

		Eyes(ElfRenderer renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, ElfRenderState state, float yRot, float xRot) {
			if (!state.asleep && state.ageInTicks % BLINKS_EVERY >= BLINK) {
				coloredCutoutModelCopyLayerRender(getParentModel(), texture("eyes", state.looks.eyes()), pose, collector, light, state, -1, 1);
			}
		}
	}

	private static final class Cloth extends RenderLayer<ElfRenderState, ElfModel> {
		private final ElfModel cloth;

		Cloth(ElfRenderer renderer, ElfModel cloth) {
			super(renderer);
			this.cloth = cloth;
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, ElfRenderState state, float yRot, float xRot) {
			Looks.Cloth worn = state.looks.cloth();
			coloredCutoutModelCopyLayerRender(cloth, texture("cloth", worn), pose, collector, light, state, -1, 1);
		}
	}

	private static final class Hair extends RenderLayer<ElfRenderState, ElfModel> {
		private final ElfModel hair;

		Hair(ElfRenderer renderer, ElfModel hair) {
			super(renderer);
			this.hair = hair;
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, ElfRenderState state, float yRot, float xRot) {
			if (state.looks.hair() != Looks.Hair.NONE) {
				coloredCutoutModelCopyLayerRender(hair, texture("hair", state.looks.hair()), pose, collector, light, state, -1, 1);
			}
		}
	}

	/** Something that only some of them have on. */
	private static final class Extra extends RenderLayer<ElfRenderState, ElfModel> {
		private final ElfModel model;
		private final Identifier texture;
		private final Predicate<ElfRenderState> isWorn;

		Extra(ElfRenderer renderer, ElfModel model, String name, Predicate<ElfRenderState> isWorn) {
			super(renderer);
			this.model = model;
			this.texture = HouseholdMod.id("textures/entity/elf/" + name + ".png");
			this.isWorn = isWorn;
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, ElfRenderState state, float yRot, float xRot) {
			if (isWorn.test(state)) {
				coloredCutoutModelCopyLayerRender(model, texture, pose, collector, light, state, -1, 1);
			}
		}
	}

	/** What it carries, in both hands in front of it. */
	private static final class Burden extends RenderLayer<ElfRenderState, ElfModel> {
		private static final float FLAT = 0.42F;
		private static final float BLOCK = 0.6F;

		Burden(ElfRenderer renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, ElfRenderState state, float yRot, float xRot) {
			if (state.load.isEmpty()) {
				return;
			}
			pose.pushPose();
			getParentModel().toHands(pose, state.lantern.isEmpty());
			pose.rotateDegrees(Axis.YP, 180);
			float size = state.loadIsBlock ? BLOCK : FLAT;
			pose.scale(size, size, size);
			state.load.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
			pose.popPose();
		}
	}

	/** Its lantern hangs from its right hand. When it sits, it has put it on the ground beside it. */
	private static final class Light extends RenderLayer<ElfRenderState, ElfModel> {
		private static final float SIZE = 0.5F;
		private static final int BRIGHT = 13;

		Light(ElfRenderer renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, ElfRenderState state, float yRot, float xRot) {
			if (state.lantern.isEmpty()) {
				return;
			}
			pose.pushPose();
			if (state.sitting) {
				pose.translate(-6 / 16F, 24 / 16F, -2 / 16F);
			} else {
				getParentModel().toLantern(pose, state);
			}
			pose.scale(-SIZE, -SIZE, SIZE);
			pose.translate(-0.5F, state.sitting ? 0 : -1, -0.5F);
			int glow = LightCoordsUtil.withBlock(light, Math.max(BRIGHT, LightCoordsUtil.block(light)));
			state.lantern.submit(pose, collector, glow, OverlayTexture.NO_OVERLAY, state.outlineColor);
			pose.popPose();
		}
	}
}
