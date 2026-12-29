package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/** A golden cow with a big head and sunflowers growing on it. */
final class MoobloomModel extends EntityModel<LivingEntityRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("moobloom"), "main");
	static final ModelLayerLocation YOUNG_LAYER = new ModelLayerLocation(EncoreMod.id("moobloom"), "young");
	private static final float STEP = 0.6662F;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart rightEar;
	private final ModelPart leftEar;
	private final ModelPart tail;
	private final ModelPart flowers;
	private final ModelPart headFlower;
	private final ModelPart[] legs;

	MoobloomModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		rightEar = head.getChild("right_ear");
		leftEar = head.getChild("left_ear");
		headFlower = head.getChild("flower");
		tail = body.getChild("tail");
		flowers = body.getChild("flowers");
		legs = new ModelPart[] {root.getChild("right_front_leg"), root.getChild("left_front_leg"),
				root.getChild("right_hind_leg"), root.getChild("left_hind_leg")};
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-6, -5, -9, 12, 11, 18)
				.texOffs(60, 0).addBox(-2.5F, 6, 2, 5, 1, 5), PartPose.offset(0, 8, 1));
		body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(60, 6).addBox(-0.5F, 0, 0, 1, 9, 1)
				.texOffs(64, 6).addBox(-1, 9, -0.5F, 2, 3, 2), PartPose.offsetAndRotation(0, -4, 9, 0.15F, 0, 0));
		PartDefinition flowers = body.addOrReplaceChild("flowers", CubeListBuilder.create(), PartPose.offset(0, -5, 0));
		flower(flowers, "one", -1.5F, -3.5F, 0.5F, 0);
		flower(flowers, "two", 2.5F, 2.5F, 1.1F, 24);
		flower(flowers, "three", -2.5F, 6, 0.2F, 0);

		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 30).addBox(-5, -5, -7, 10, 9, 8)
				.texOffs(40, 30).addBox(-3, 0.5F, -8, 6, 4, 1)
				.texOffs(56, 30).addBox(-5, -8, -2.5F, 2, 3, 2)
				.texOffs(56, 30).addBox(3, -8, -2.5F, 2, 3, 2), PartPose.offset(0, 4, -9));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(40, 36).addBox(-3, -1, -0.5F, 3, 3, 1), PartPose.offsetAndRotation(-5, -2, -2, 0, 0, -0.2F));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(40, 36).mirror().addBox(0, -1, -0.5F, 3, 3, 1), PartPose.offsetAndRotation(5, -2, -2, 0, 0, 0.2F));
		flower(head.addOrReplaceChild("flower", CubeListBuilder.create(), PartPose.offset(0, -5, -3)), "bloom", 0, 0, Mth.PI / 4, 0);

		CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 48).addBox(-2, 0, -2, 4, 11, 4);
		root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-3.8F, 13, -5));
		root.addOrReplaceChild("left_front_leg", leg, PartPose.offset(3.8F, 13, -5));
		root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-3.8F, 13, 7.5F));
		root.addOrReplaceChild("left_hind_leg", leg, PartPose.offset(3.8F, 13, 7.5F));
		return LayerDefinition.create(mesh, 96, 64);
	}

	/** Two crossed pictures, as plants are drawn. */
	private static void flower(PartDefinition on, String name, float x, float z, float turn, int along) {
		PartDefinition stem = on.addOrReplaceChild(name, CubeListBuilder.create().texOffs(20 + along, 50).addBox(-6, -12, 0, 12, 12, 0),
				PartPose.offsetAndRotation(x, 0, z, 0, turn, 0));
		stem.addOrReplaceChild("across", CubeListBuilder.create().texOffs(20 + along, 50).addBox(-6, -12, 0, 12, 12, 0), PartPose.rotation(0, Mth.HALF_PI, 0));
	}

	@Override
	public void setupAnim(LivingEntityRenderState state) {
		super.setupAnim(state);
		float step = state.walkAnimationPos * STEP;
		float pace = state.walkAnimationSpeed;
		for (int i = 0; i < legs.length; i++) {
			boolean together = i == 0 || i == 3;
			legs[i].xRot = Mth.cos(step + (together ? 0 : Mth.PI)) * 1.2F * pace;
		}
		head.xRot = state.xRot * Mth.DEG_TO_RAD + Mth.cos(step * 2) * 0.06F * pace;
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		float flick = Math.max(0, Mth.sin(state.ageInTicks * 0.05F) - 0.9F) * Mth.sin(state.ageInTicks * 1.5F) * 4;
		rightEar.zRot -= flick;
		leftEar.zRot += flick;
		tail.zRot = Mth.sin(state.ageInTicks * 0.08F) * 0.2F;
		tail.xRot += 0.4F * pace;
		flowers.getAllParts().stream().filter(part -> part != flowers).forEach(part -> part.xRot = Mth.sin(state.ageInTicks * 0.07F) * 0.05F);
		flowers.visible = !state.isBaby;
		headFlower.visible = !state.isBaby;
	}
}
