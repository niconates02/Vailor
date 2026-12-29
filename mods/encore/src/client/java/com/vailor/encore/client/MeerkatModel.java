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
import net.minecraft.util.Mth;

/** Long and low on all fours, straight as a post on its hind legs. The body turns about the hips to change between the two. */
final class MeerkatModel extends EntityModel<MeerkatRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("meerkat"), "main");
	static final ModelLayerLocation YOUNG_LAYER = new ModelLayerLocation(EncoreMod.id("meerkat"), "young");
	private static final float STRAIGHT_UP = 1.42F;
	private static final float DEPTH = 21;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart rightHand;
	private final ModelPart leftHand;
	private final ModelPart rightFoot;
	private final ModelPart leftFoot;
	private final ModelPart tail;

	MeerkatModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		rightHand = body.getChild("right_hand");
		leftHand = body.getChild("left_hand");
		rightFoot = root.getChild("right_foot");
		leftFoot = root.getChild("left_foot");
		tail = root.getChild("tail");
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2, -2, -9, 4, 4, 10), PartPose.offset(0, 18, 2));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(28, 0).addBox(-2.5F, -3, -3, 5, 4, 4)
				.texOffs(46, 0).addBox(-1.5F, -1, -5, 3, 2, 2), PartPose.offset(0, -1, -9));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(46, 4).addBox(-1, -0.5F, -0.5F, 1, 1, 1), PartPose.offset(-2.3F, -1.5F, -0.5F));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(46, 4).mirror().addBox(0, -0.5F, -0.5F, 1, 1, 1), PartPose.offset(2.3F, -1.5F, -0.5F));
		body.addOrReplaceChild("right_hand", CubeListBuilder.create().texOffs(56, 0).addBox(-0.5F, 0, -0.5F, 1, 4, 1), PartPose.offset(-1.4F, 2, -8));
		body.addOrReplaceChild("left_hand", CubeListBuilder.create().texOffs(56, 0).mirror().addBox(-0.5F, 0, -0.5F, 1, 4, 1), PartPose.offset(1.4F, 2, -8));
		root.addOrReplaceChild("right_foot", CubeListBuilder.create().texOffs(56, 5).addBox(-1, 0, -1, 2, 5, 2), PartPose.offset(-1.5F, 19, 2));
		root.addOrReplaceChild("left_foot", CubeListBuilder.create().texOffs(56, 5).mirror().addBox(-1, 0, -1, 2, 5, 2), PartPose.offset(1.5F, 19, 2));
		root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 14).addBox(-0.5F, -0.5F, 0, 1, 1, 11), PartPose.offset(0, 17.5F, 3));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(MeerkatRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float walk = state.walkAnimationPos * 1.6F;
		float pace = Math.min(1, state.walkAnimationSpeed);
		float up = Math.max(state.upright, state.underground);
		float down = 1 - up;

		body.xRot = -STRAIGHT_UP * up + Mth.cos(walk * 2) * 0.06F * pace * down;
		head.xRot = STRAIGHT_UP * up + state.xRot * Mth.DEG_TO_RAD;
		// On its hind legs its neck turns about what is then the length of the body.
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.y += 1 * up;
		head.z -= 0.6F * up;

		rightHand.xRot = Mth.cos(walk) * 1.1F * pace * down + (1.25F + Mth.sin(age * 0.08F) * 0.08F) * up;
		leftHand.xRot = -Mth.cos(walk) * 1.1F * pace * down + (1.25F - Mth.sin(age * 0.08F) * 0.08F) * up;
		rightHand.zRot = -0.25F * up;
		leftHand.zRot = 0.25F * up;
		rightFoot.xRot = -Mth.cos(walk) * 1.1F * pace * down;
		leftFoot.xRot = Mth.cos(walk) * 1.1F * pace * down;
		tail.xRot = (0.35F - 0.3F * pace) * down - 0.5F * up;
		tail.yRot = Mth.sin(age * 0.07F) * 0.2F;

		// Down the hole, looking out over the rim every few seconds.
		float peek = Math.clamp(Mth.sin(age * 0.06F) * 3 - 1.5F, 0F, 1F);
		root.y += state.underground * (DEPTH - 8 * peek);
	}
}
