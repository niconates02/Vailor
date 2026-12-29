package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.animal.Amphibian.Stance;
import com.vailor.encore.infrastructure.penguin.Penguin;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class PenguinRenderer extends AgeableMobRenderer<Penguin, PenguinRenderState, PenguinModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/penguin.png");
	private static final Identifier CHICK = EncoreMod.id("textures/entity/penguin_chick.png");

	PenguinRenderer(EntityRendererProvider.Context context) {
		super(context, new PenguinModel(context.bakeLayer(PenguinModel.LAYER)), new PenguinModel(context.bakeLayer(PenguinModel.YOUNG_LAYER)), 0.35F);
	}

	@Override
	public PenguinRenderState createRenderState() {
		return new PenguinRenderState();
	}

	@Override
	public void extractRenderState(Penguin penguin, PenguinRenderState state, float partialTicks) {
		super.extractRenderState(penguin, state, partialTicks);
		state.swimming = penguin.isInWater();
		state.sliding = penguin.taken(Stance.SLIDING, partialTicks);
		state.huddled = penguin.taken(Stance.HUDDLED, partialTicks);
		state.peck = Mth.sin(penguin.getSwingAnimation(partialTicks) * Mth.PI);
	}

	/** Under water it points where it swims. */
	@Override
	protected void setupRotations(PenguinRenderState state, PoseStack pose, float bodyRot, float scale) {
		super.setupRotations(state, pose, bodyRot, scale);
		if (state.swimming) {
			float middle = state.boundingBoxHeight / 2 / scale;
			pose.translate(0, middle, 0);
			pose.rotateDegrees(Axis.XP, -state.xRot);
			pose.translate(0, -middle, 0);
		}
	}

	@Override
	public Identifier getTextureLocation(PenguinRenderState state) {
		return state.isBaby ? CHICK : TEXTURE;
	}
}
