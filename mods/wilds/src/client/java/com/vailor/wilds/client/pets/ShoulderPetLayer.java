package com.vailor.wilds.client.pets;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.CollarLayer;
import com.vailor.wilds.infrastructure.pets.Shoulders;
import com.vailor.wilds.infrastructure.pets.Shoulders.Rider;
import com.vailor.wilds.infrastructure.pets.Shoulders.Riders;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/** Draws our pets on the shoulders of players. */
final class ShoulderPetLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final float SIZE = 0.8F;
	private final Map<EntityType<?>, AnimalModel> models = new HashMap<>();

	private ShoulderPetLayer(RenderLayerParent<AvatarRenderState, PlayerModel> player, EntityRendererProvider.Context context) {
		super(player);
		PetRenderer.LOOKS.forEach((type, look) -> models.put(type, look.model().apply(context.bakeLayer(look.layer()))));
	}

	static void register() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> player) {
				helper.register(new ShoulderPetLayer(player, context));
			}
		});
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState player, float yRot, float xRot) {
		Entity entity = Minecraft.getInstance().level == null || player.isInvisible ? null
				: Minecraft.getInstance().level.getEntity(player.id);
		Riders riders = entity == null ? null : entity.getAttached(Shoulders.RIDERS);
		if (riders != null) {
			draw(riders.left(), true, pose, collector, light, player, yRot, xRot);
			draw(riders.right(), false, pose, collector, light, player, yRot, xRot);
		}
	}

	private void draw(Optional<Rider> rider, boolean left, PoseStack pose, SubmitNodeCollector collector, int light,
			AvatarRenderState player, float yRot, float xRot) {
		AnimalModel model = rider.map(Rider::type).map(models::get).orElse(null);
		if (model == null) {
			return;
		}
		PetRenderState state = new PetRenderState();
		state.onShoulder = true;
		state.ageInTicks = player.ageInTicks;
		state.yRot = yRot;
		state.xRot = xRot;
		state.variant = rider.get().variant();
		pose.pushPose();
		// Its feet, 1.5 blocks down in every model, go on top of the shoulder.
		pose.translate(left ? 0.38F : -0.38F, (player.isCrouching ? 0.2F : 0) - 1.5F * SIZE, 0);
		pose.scale(SIZE, SIZE, SIZE);
		collector.submitModel(model, state, pose, model.renderType(PetRenderer.LOOKS.get(rider.get().type()).texture(state.variant)),
				light, OverlayTexture.NO_OVERLAY, PetRenderer.tint(rider.get().type(), state.variant), null, player.outlineColor);
		rider.get().collar().ifPresent(colour -> {
			model.setupAnim(state);
			CollarLayer.draw(model, rider.get().type(), colour, pose, collector, light, player.outlineColor);
		});
		pose.popPose();
	}
}
