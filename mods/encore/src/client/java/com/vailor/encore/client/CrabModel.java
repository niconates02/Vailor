package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A flat box on six thin legs, with one claw nearly as large as the rest of it. */
final class CrabModel extends EntityModel<CrabRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("crab"), "main");
	static final ModelLayerLocation YOUNG_LAYER = new ModelLayerLocation(EncoreMod.id("crab"), "young");
	private static final int LEGS = 3;

	private final ModelPart shell;
	private final ModelPart bigClaw;
	private final ModelPart bigPincer;
	private final ModelPart smallClaw;
	private final ModelPart smallPincer;
	private final ModelPart leftEye;
	private final ModelPart rightEye;
	private final ModelPart[] leftLegs = new ModelPart[LEGS];
	private final ModelPart[] rightLegs = new ModelPart[LEGS];

	CrabModel(ModelPart root) {
		super(root);
		shell = root.getChild("shell");
		bigClaw = shell.getChild("big_claw");
		bigPincer = bigClaw.getChild("pincer");
		smallClaw = shell.getChild("small_claw");
		smallPincer = smallClaw.getChild("pincer");
		leftEye = shell.getChild("left_eye");
		rightEye = shell.getChild("right_eye");
		for (int i = 0; i < LEGS; i++) {
			leftLegs[i] = shell.getChild("left_leg_" + i);
			rightLegs[i] = shell.getChild("right_leg_" + i);
		}
	}

	/** Texture positions match art/animals.py. */
	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition shell = mesh.getRoot().addOrReplaceChild("shell", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5.5F, -2, -4, 11, 4, 8), PartPose.offset(0, 18.5F, 0));
		CubeListBuilder eye = CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -3, -0.5F, 1, 4, 1, new CubeDeformation(0.2F));
		shell.addOrReplaceChild("left_eye", eye, PartPose.offset(2.5F, -2, -3.7F));
		shell.addOrReplaceChild("right_eye", eye, PartPose.offset(-2.5F, -2, -3.7F));
		// The left claw is the big one.
		shell.addOrReplaceChild("big_claw", CubeListBuilder.create()
				.texOffs(38, 0).addBox(-1, -1, -3, 2, 2, 3)
				.texOffs(0, 12).addBox(-3, -4, -7, 6, 7, 5)
				.texOffs(22, 12).addBox(-2.5F, -4, -12, 5, 4, 5), PartPose.offsetAndRotation(4.5F, 0, -3, 0.12F, 0.45F, 0))
				.addOrReplaceChild("pincer", CubeListBuilder.create()
						.texOffs(42, 12).addBox(-2, 0, -4.5F, 4, 2, 5), PartPose.offset(0, 1, -6.8F));
		shell.addOrReplaceChild("small_claw", CubeListBuilder.create()
				.texOffs(38, 0).addBox(-1, -1, -3, 2, 2, 3)
				.texOffs(0, 24).addBox(-1.5F, -1.5F, -5.5F, 3, 3, 3)
				.texOffs(12, 24).addBox(-1.5F, -1.5F, -8, 3, 2, 3), PartPose.offsetAndRotation(-4.5F, 0.5F, -3, 0.1F, -0.25F, 0))
				.addOrReplaceChild("pincer", CubeListBuilder.create()
						.texOffs(24, 24).addBox(-1, 0, -2, 2, 1, 3), PartPose.offset(0, 0.5F, -5.5F));
		for (int side = -1; side <= 1; side += 2) {
			for (int i = 0; i < LEGS; i++) {
				shell.addOrReplaceChild((side > 0 ? "left" : "right") + "_leg_" + i, CubeListBuilder.create().mirror(side < 0)
						.texOffs(34, 24).addBox(side > 0 ? 0 : -6, -0.5F, -0.5F, 6, 1, 1),
						PartPose.offsetAndRotation(side * 4.8F, 1.2F, -0.8F + 2.1F * i, 0, side * (0.25F - 0.3F * i), side * 0.72F));
			}
		}
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(CrabRenderState state) {
		super.setupAnim(state);
		float speed = Math.min(1, state.walkAnimationSpeed * 2);
		// Sideways, as crabs go.
		shell.yRot += Mth.HALF_PI * Math.min(1, speed * 1.5F);
		for (int i = 0; i < LEGS; i++) {
			float step = Mth.cos(state.walkAnimationPos * 2.2F + i * Mth.PI * 0.66F) * 0.4F * speed;
			leftLegs[i].zRot += step;
			rightLegs[i].zRot += step;
		}
		bigClaw.visible = state.claw > 0;
		bigClaw.xScale = bigClaw.yScale = bigClaw.zScale = state.claw;
		bigClaw.xRot -= state.waving * (1 + 0.35F * Mth.sin(state.ageInTicks * 0.45F)) + 0.7F * state.pinch;
		bigClaw.yRot += state.waving * 0.4F * Mth.cos(state.ageInTicks * 0.45F);
		smallClaw.xRot -= 0.7F * state.pinch;
		bigPincer.xRot += 0.12F + 0.5F * state.pinch + 0.25F * state.waving;
		smallPincer.xRot += 0.12F + 0.5F * state.pinch;
		leftEye.zRot += 0.08F + 0.08F * Mth.sin(state.ageInTicks * 0.09F);
		rightEye.zRot -= 0.08F + 0.08F * Mth.sin(state.ageInTicks * 0.07F);
		shell.y += 5.5F * state.buried;
		bigClaw.y += 3 * state.buried;
		smallClaw.y += 2 * state.buried;
		leftEye.y -= 0.5F * state.buried;
		rightEye.y -= 0.5F * state.buried;
	}
}
