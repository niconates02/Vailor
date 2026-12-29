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

/** Heavy and hunched. The bare head is pushed forward and level out of a thick ruff, and the wings hang past the tail. */
final class VultureModel extends EntityModel<VultureRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("vulture"), "main");
	/** How far its back slopes down behind. */
	private static final float HUNCH = 0.27F;

	private final ModelPart body;
	private final ModelPart ruff;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart leftFolded;
	private final ModelPart rightFolded;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftTip;
	private final ModelPart rightTip;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	VultureModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		ruff = body.getChild("ruff");
		neck = ruff.getChild("neck");
		head = neck.getChild("head");
		leftFolded = body.getChild("left_folded");
		rightFolded = body.getChild("right_folded");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftTip = leftWing.getChild("tip");
		rightTip = rightWing.getChild("tip");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/animals.py. */
	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3.5F, -4, -5, 7, 8, 11)
				.texOffs(36, 0).addBox(-2.5F, -1, 6, 5, 2, 5), PartPose.offsetAndRotation(0, 12.5F, 0, -HUNCH, 0, 0));
		PartDefinition ruff = body.addOrReplaceChild("ruff", CubeListBuilder.create()
				.texOffs(0, 19).addBox(-4, -4.5F, -3, 8, 8, 4), PartPose.offsetAndRotation(0, 0, -4.5F, HUNCH, 0, 0));
		PartDefinition neck = ruff.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(24, 19).addBox(-1.5F, -1.5F, -3, 3, 3, 4), PartPose.offset(0, -2.5F, -3));
		neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(38, 19).addBox(-2, -2.5F, -4, 4, 4, 5)
				.texOffs(56, 19).addBox(-1.5F, -1.5F, -7, 3, 3, 3)
				.texOffs(56, 25).addBox(-1, -1.5F, -8.5F, 2, 4, 2), PartPose.offset(0, 0, -2));
		body.addOrReplaceChild("left_folded", CubeListBuilder.create()
				.texOffs(0, 31).addBox(0, 0, 0, 2, 8, 17), PartPose.offsetAndRotation(3, -4.7F, -4.5F, -0.08F, 0.04F, 0));
		body.addOrReplaceChild("right_folded", CubeListBuilder.create().mirror()
				.texOffs(0, 31).addBox(-2, 0, 0, 2, 8, 17), PartPose.offsetAndRotation(-3, -4.7F, -4.5F, -0.08F, -0.04F, 0));
		wing(body, "left_wing", 1);
		wing(body, "right_wing", -1);
		leg(root, "left_leg", 1);
		leg(root, "right_leg", -1);
		return LayerDefinition.create(mesh, 128, 64);
	}

	private static void wing(PartDefinition body, String name, int side) {
		body.addOrReplaceChild(name, CubeListBuilder.create().mirror(side < 0)
				.texOffs(38, 32).addBox(side > 0 ? 0 : -13, 0, -3, 13, 1, 11), PartPose.offset(side * 3, -3.5F, -1))
				.addOrReplaceChild("tip", CubeListBuilder.create().mirror(side < 0)
						.texOffs(38, 46).addBox(side > 0 ? 0 : -12, 0, -3, 12, 1, 11, new CubeDeformation(-0.05F)), PartPose.offset(side * 13, 0, 0));
	}

	private static void leg(PartDefinition root, String name, int side) {
		root.addOrReplaceChild(name, CubeListBuilder.create().mirror(side < 0)
				.texOffs(64, 0).addBox(-1.5F, 0, -1.5F, 3, 5, 3)
				.texOffs(76, 0).addBox(-0.5F, 5, -0.5F, 1, 4, 1)
				.texOffs(80, 0).addBox(-1.5F, 8.05F, -3, 3, 1, 4), PartPose.offset(side * 2, 15, 1));
	}

	@Override
	public void setupAnim(VultureRenderState state) {
		super.setupAnim(state);
		float air = state.spread;
		float ground = 1 - air;
		boolean flying = air > 0.3F;
		leftFolded.visible = rightFolded.visible = !flying;
		leftWing.visible = rightWing.visible = flying;
		head.yRot += Math.clamp(state.yRot, -60, 60) * Mth.DEG_TO_RAD * ground;
		head.xRot += Math.clamp(state.xRot, -30, 40) * Mth.DEG_TO_RAD * ground;
		// It walks like an old man, rocking from side to side.
		float step = Mth.cos(state.walkAnimationPos * 0.9F) * state.walkAnimationSpeed * ground;
		leftLeg.xRot += 0.8F * step + 1.4F * air;
		rightLeg.xRot += -0.8F * step + 1.4F * air;
		body.zRot += 0.1F * step;
		// Level in the air, with the neck drawn in.
		body.xRot += (HUNCH - 0.05F) * air;
		ruff.xRot -= (HUNCH - 0.05F) * air;
		neck.z += 1.5F * air;
		neck.xRot += 0.9F * state.peck;
		// Mostly gliding, wings in a shallow V, with a few slow beats now and then.
		float beat = Mth.sin(state.ageInTicks * 0.45F) * 0.5F * Math.max(0, Mth.sin(state.ageInTicks * 0.045F));
		leftWing.zRot -= 0.18F + beat;
		rightWing.zRot += 0.18F + beat;
		leftTip.zRot -= 0.12F + beat * 0.6F;
		rightTip.zRot += 0.12F + beat * 0.6F;
	}
}
