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

/** An upright block with a red beak and golden brows like horns. It lies flat to slide and to swim. */
final class PenguinModel extends EntityModel<PenguinRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("penguin"), "main");
	static final ModelLayerLocation YOUNG_LAYER = new ModelLayerLocation(EncoreMod.id("penguin"), "young");
	private static final float FLAT = Mth.HALF_PI;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart leftBrow;
	private final ModelPart rightBrow;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart tail;
	private final ModelPart leftFoot;
	private final ModelPart rightFoot;

	PenguinModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		leftBrow = head.getChild("left_brow");
		rightBrow = head.getChild("right_brow");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		tail = body.getChild("tail");
		leftFoot = body.getChild("left_foot");
		rightFoot = body.getChild("right_foot");
	}

	/** Texture positions match art/penguin.py. */
	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -5, -4, 10, 11, 8), PartPose.offset(0, 17, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 19).addBox(-4, -6, -4, 8, 6, 7)
				.texOffs(36, 16).addBox(-1, -4, -7, 2, 2, 3)
				.texOffs(46, 16).addBox(-1, -2, -7, 2, 1, 1), PartPose.offset(0, -5, 0));
		brow(head, "left_brow", 1);
		brow(head, "right_brow", -1);
		body.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(36, 0).addBox(0, 0, -3, 1, 9, 6), PartPose.offset(5, -4.5F, 0));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(36, 0).addBox(-1, 0, -3, 1, 9, 6), PartPose.offset(-5, -4.5F, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(14, 33).addBox(-1.5F, 0, 0, 3, 1, 2), PartPose.offsetAndRotation(0, 4.5F, 3.8F, -0.3F, 0, 0));
		body.addOrReplaceChild("left_foot", CubeListBuilder.create()
				.texOffs(0, 33).addBox(-1.5F, 0, -4, 3, 1, 4), PartPose.offset(2.5F, 6, -1));
		body.addOrReplaceChild("right_foot", CubeListBuilder.create().mirror()
				.texOffs(0, 33).addBox(-1.5F, 0, -4, 3, 1, 4), PartPose.offset(-2.5F, 6, -1));
		return LayerDefinition.create(mesh, 64, 64);
	}

	/** Out from the beak along the edge of the face, up at the corner, and back along the side of the head. */
	private static void brow(PartDefinition head, String name, int side) {
		boolean right = side < 0;
		head.addOrReplaceChild(name, CubeListBuilder.create().mirror(right)
				.texOffs(36, 22).addBox(right ? -5 : 1, 0, 0, 4, 1, 1)
				.texOffs(36, 25).addBox(right ? -5 : 4, -2, 0, 1, 2, 1)
				.texOffs(40, 25).addBox(right ? -5 : 4, -2, 1, 1, 1, 3), PartPose.offset(0, -5, -5));
	}

	@Override
	public void setupAnim(PenguinRenderState state) {
		super.setupAnim(state);
		leftBrow.visible = rightBrow.visible = !state.isBaby;
		float flat = state.swimming ? 1 : state.sliding;
		float upright = 1 - flat;
		float step = Mth.cos(state.walkAnimationPos * 1.1F) * Math.min(1, state.walkAnimationSpeed * 1.6F) * upright;
		// Waddles: the whole bird tips from foot to foot.
		body.zRot += 0.16F * step;
		leftFoot.xRot -= 0.5F * Math.max(0, step);
		rightFoot.xRot -= 0.5F * Math.max(0, -step);
		leftWing.zRot -= 0.25F * Math.abs(step);
		rightWing.zRot += 0.25F * Math.abs(step);
		head.xRot += state.xRot * Mth.DEG_TO_RAD * upright;
		head.yRot += state.yRot * Mth.DEG_TO_RAD * upright;

		body.xRot += FLAT * flat;
		body.y += 3 * flat;
		head.xRot -= FLAT * 0.9F * flat;
		tail.xRot -= 0.8F * flat;
		leftFoot.xRot += FLAT * flat;
		rightFoot.xRot += FLAT * flat;
		leftWing.zRot -= 0.6F * state.sliding;
		rightWing.zRot += 0.6F * state.sliding;
		if (state.swimming) {
			float beat = Mth.sin(state.ageInTicks * 0.45F) * (0.25F + 0.5F * Math.min(1, state.walkAnimationSpeed));
			leftWing.zRot -= 0.6F + beat;
			rightWing.zRot += 0.6F + beat;
		}

		head.y += 2 * state.huddled;
		head.xRot += 0.3F * state.huddled;
		body.zRot += Mth.sin(state.ageInTicks * 0.06F) * 0.03F * state.huddled;
		head.xRot += 0.4F * state.peck;
	}
}
