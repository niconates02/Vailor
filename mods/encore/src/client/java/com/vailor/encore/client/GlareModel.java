package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.encore.EncoreMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A floating bush: vines over vines, all of uneven length and fewer towards the ground, and two eyes in a dark gap in front. */
final class GlareModel extends EntityModel<GlareRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("glare"), "main");
	static final ModelLayerLocation YOUNG_LAYER = new ModelLayerLocation(EncoreMod.id("glare"), "young");

	private final ModelPart body;
	private final ModelPart brow;
	private final ModelPart eyes;
	private final ModelPart skirt;
	private final ModelPart roots;

	GlareModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		brow = body.getChild("brow");
		eyes = body.getChild("eyes");
		skirt = body.getChild("skirt");
		roots = body.getChild("roots");
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5.5F, -6, -5, 11, 9, 10)
				.texOffs(0, 19).addBox(-6, -6.5F, -5.5F, 12, 11, 11), PartPose.offset(0, 15, 0));
		body.addOrReplaceChild("brow", CubeListBuilder.create().texOffs(0, 57).addBox(-6.5F, 0, -1, 13, 4, 1), PartPose.offset(0, -6.6F, -5.1F));
		body.addOrReplaceChild("eyes", CubeListBuilder.create().texOffs(44, 0).addBox(-4, 0, 0, 3, 2, 0.1F)
				.texOffs(44, 0).addBox(1, 0, 0, 3, 2, 0.1F), PartPose.offset(0, -2.4F, -5.15F));
		body.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(0, 42).addBox(-5, 0, -4.5F, 10, 6, 9), PartPose.offset(0, 2, 0));
		body.addOrReplaceChild("roots", CubeListBuilder.create().texOffs(40, 42).addBox(-3, 0, -2.5F, 6, 5, 5), PartPose.offset(0, 4.5F, 0));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(GlareRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float sulk = state.sulk;
		float pace = Math.min(1, state.walkAnimationSpeed);
		body.y += Mth.sin(age * 0.1F) * 0.9F * (1 - 0.6F * sulk);
		body.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6F + Mth.sin(age * 1.9F) * 0.05F * sulk;
		body.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F + pace * 0.3F + 0.12F * sulk;

		// The whole face is in the brow: it comes down over half the eyes.
		brow.y += 1.8F * sulk + 0.15F * Mth.sin(age * 0.07F);
		eyes.y += 0.4F * sulk;
		// What hangs lower follows later.
		skirt.xRot = Mth.sin(age * 0.1F - 0.8F) * 0.06F + pace * 0.25F;
		skirt.zRot = Mth.cos(age * 0.07F) * 0.05F;
		roots.xRot = Mth.sin(age * 0.1F - 1.6F) * 0.12F + pace * 0.5F;
		roots.zRot = Mth.cos(age * 0.07F - 0.8F) * 0.1F;
	}

	/** The end of the vines, where it carries a torch. */
	void toRoots(PoseStack pose) {
		body.translateAndRotate(pose);
		roots.translateAndRotate(pose);
		pose.translate(0, 0.3F, 0);
		pose.rotateDegrees(Axis.XP, 180);
	}
}
