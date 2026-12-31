package com.vailor.wilds.client.coast;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.coast.Pelican;
import com.vailor.wilds.infrastructure.coast.SeaOtter;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

/** The kit's renderer, telling the model what the animal does on its back, with its pouch and in the air, and showing what a gull has in its bill. */
final class CoastRenderer<T extends WildAnimal> extends AnimalRenderer<T> {
	private final ItemModelResolver items;

	CoastRenderer(Parts parts) {
		super(parts);
		this.items = parts.context().getItemModelResolver();
		addLayer(new InTheBill(this));
	}

	@Override
	public AnimalRenderState createRenderState() {
		return new CoastRenderState();
	}

	@Override
	public void extractRenderState(T animal, AnimalRenderState state, float partialTicks) {
		super.extractRenderState(animal, state, partialTicks);
		CoastRenderState coast = (CoastRenderState) state;
		coast.shown = animal instanceof Gestures.Owner owner ? owner.gestures().shown(partialTicks) : Gestures.Shown.NONE;
		if (animal instanceof SeaOtter otter) {
			coast.floating = otter.floating(partialTicks);
			coast.shell = otter.hasShell();
		}
		if (animal instanceof Pelican pelican) {
			coast.pouch = pelican.pouch(partialTicks);
			coast.dive = pelican.dive(partialTicks);
		}
		items.updateForLiving(coast.carried, animal.getMainHandItem(), ItemDisplayContext.GROUND, animal);
	}

	private static final class InTheBill extends RenderLayer<AnimalRenderState, AnimalModel> {
		InTheBill(CoastRenderer<?> renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AnimalRenderState state, float yRot, float xRot) {
			CoastRenderState coast = (CoastRenderState) state;
			if (coast.carried.isEmpty()) {
				return;
			}
			pose.pushPose();
			getParentModel().toHand(pose);
			pose.rotateDegrees(Axis.XP, 180);
			pose.scale(0.7F, 0.7F, 0.7F);
			coast.carried.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
			pose.popPose();
		}
	}
}
