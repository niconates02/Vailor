package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.rascal.HideAndSeek.Stage;
import com.vailor.encore.infrastructure.rascal.Rascal;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class RascalRenderer extends MobRenderer<Rascal, RascalRenderState, RascalModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/rascal.png");

	/** Made when first needed: renderers are built before items have their components. */
	private ItemStack bait = ItemStack.EMPTY;
	private final ItemModelResolver items;

	RascalRenderer(EntityRendererProvider.Context context) {
		super(context, new RascalModel(context.bakeLayer(RascalModel.LAYER)), 0.35F);
		items = context.getItemModelResolver();
		addLayer(new Bait(this));
	}

	@Override
	public RascalRenderState createRenderState() {
		return new RascalRenderState();
	}

	@Override
	public void extractRenderState(Rascal rascal, RascalRenderState state, float partialTicks) {
		super.extractRenderState(rascal, state, partialTicks);
		state.crouch = rascal.crouch(partialTicks);
		state.tells = rascal.stage() == Stage.TELLS;
		items.updateForLiving(state.bait, state.tells ? bait() : ItemStack.EMPTY, ItemDisplayContext.FIXED, rascal);
		state.hasPresent = rascal.stage() != Stage.DONE;
	}

	private ItemStack bait() {
		if (bait.isEmpty()) {
			bait = new ItemStack(Items.IRON_PICKAXE);
			bait.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		}
		return bait;
	}

	@Override
	public Identifier getTextureLocation(RascalRenderState state) {
		return TEXTURE;
	}

	private static final class Bait extends RenderLayer<RascalRenderState, RascalModel> {
		private static final float SIZE = 0.8F;
		/** From the middle of the picture to where a hand closes around the handle. */
		private static final float GRIP = 0.26F;

		Bait(RascalRenderer renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, RascalRenderState state, float yRot, float xRot) {
			if (state.bait.isEmpty()) {
				return;
			}
			pose.pushPose();
			getParentModel().toHand(pose);
			// Its flat side to whoever stands in front, the head of the tool away from its own.
			pose.scale(SIZE, SIZE, SIZE);
			pose.translate(-GRIP, GRIP, 0);
			state.bait.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
			pose.popPose();
		}
	}
}
