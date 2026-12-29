package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.barnacle.Barnacle;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class BarnacleRenderer extends MobRenderer<Barnacle, BarnacleRenderState, BarnacleModel> {
	private static final Identifier TEXTURE = EncoreMod.id("textures/entity/barnacle.png");
	private static final Identifier TONGUE = EncoreMod.id("textures/entity/barnacle_tongue.png");
	private static final double SHORTEST = 0.1;

	private final Flesh tongue;
	private final Flesh tip;

	BarnacleRenderer(EntityRendererProvider.Context context) {
		super(context, new BarnacleModel(context.bakeLayer(BarnacleModel.LAYER)), 0.8F);
		tongue = new Flesh(context, BarnacleModel.TONGUE_LAYER);
		tip = new Flesh(context, BarnacleModel.TIP_LAYER);
	}

	@Override
	public BarnacleRenderState createRenderState() {
		return new BarnacleRenderState();
	}

	@Override
	public void extractRenderState(Barnacle barnacle, BarnacleRenderState state, float partialTicks) {
		super.extractRenderState(barnacle, state, partialTicks);
		state.jaw = barnacle.jaw(partialTicks);
		state.mouth = barnacle.mouth().subtract(barnacle.position());
		state.tongue = barnacle.tongue(partialTicks);
	}

	@Override
	public void submit(BarnacleRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		float length = (float) state.tongue.length();
		if (length < SHORTEST) {
			return;
		}
		Vec3 way = state.tongue.scale(1 / length);
		pose.pushPose();
		pose.translate(state.mouth.x, state.mouth.y, state.mouth.z);
		pose.rotate(new Quaternionf().rotationTo(0, 0, 1, (float) way.x, (float) way.y, (float) way.z));
		pose.pushPose();
		pose.scale(1, 1, length);
		collector.submitModel(tongue, state, pose, TONGUE, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		pose.translate(0, 0, length);
		collector.submitModel(tip, state, pose, TONGUE, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
	}

	@Override
	protected AABB getBoundingBoxForCulling(Barnacle barnacle, float partialTicks) {
		return super.getBoundingBoxForCulling(barnacle, partialTicks).expandTowards(barnacle.tongue(partialTicks)).inflate(0.5);
	}

	@Override
	public Identifier getTextureLocation(BarnacleRenderState state) {
		return TEXTURE;
	}

	/** A piece that does not move by itself. */
	private static final class Flesh extends EntityModel<EntityRenderState> {
		Flesh(EntityRendererProvider.Context context, ModelLayerLocation layer) {
			this(context.bakeLayer(layer));
		}

		private Flesh(ModelPart root) {
			super(root);
		}
	}
}
