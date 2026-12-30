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

/** A long black box on thin bare legs. A thick bare neck rises straight from the chest, with a head a little wider than itself. */
final class OstrichModel extends EntityModel<OstrichRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("ostrich"), "main");
	static final ModelLayerLocation YOUNG_LAYER = new ModelLayerLocation(EncoreMod.id("ostrich"), "young");
	/** How far down it sits, in pixels. */
	private static final float SITS = 12;

	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart post;
	private final ModelPart head;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart tail;
	private final ModelPart saddle;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;
	private final ModelPart leftShin;
	private final ModelPart rightShin;

	OstrichModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		post = neck.getChild("post");
		head = post.getChild("head");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		tail = body.getChild("tail");
		saddle = body.getChild("saddle");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
		leftShin = leftLeg.getChild("shin");
		rightShin = rightLeg.getChild("shin");
	}

	/** Texture positions match art/animals.py. */
	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -7, -8, 10, 13, 17)
				.texOffs(54, 0).addBox(-4, -5, -12, 8, 9, 4), PartPose.offset(0, 3, 1));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(78, 0).addBox(-2.5F, -7, -5, 5, 9, 6), PartPose.offset(0, 1, -11.5F));
		PartDefinition post = neck.addOrReplaceChild("post", CubeListBuilder.create()
				.texOffs(100, 0).addBox(-2, -7, -2, 4, 7, 4), PartPose.offset(0, -7, -1.5F));
		post.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(78, 15).addBox(-2.5F, -5, -3.5F, 5, 5, 6)
				.texOffs(100, 15).addBox(-2, -2.6F, -7.5F, 4, 2, 4), PartPose.offset(0, -6, 0));
		body.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(0, 32).addBox(0, 0, 0, 1, 9, 14), PartPose.offset(5, -5, -6));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(0, 32).addBox(-1, 0, 0, 1, 9, 14), PartPose.offset(-5, -5, -6));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(54, 13).addBox(-3, 0, 0, 6, 7, 3), PartPose.offsetAndRotation(0, -4, 8.5F, 0.35F, 0, 0));
		body.addOrReplaceChild("saddle", CubeListBuilder.create()
				.texOffs(52, 36).addBox(-5, -7, -4, 10, 6, 8, new CubeDeformation(1.1F))
				.texOffs(52, 51).addBox(-3, -9.5F, -5, 6, 2, 2)
				.texOffs(52, 56).addBox(-3, -9.5F, 3, 6, 2, 2), PartPose.ZERO);
		leg(root, "left_leg", false);
		leg(root, "right_leg", true);
		return LayerDefinition.create(mesh, 128, 64);
	}

	private static void leg(PartDefinition root, String name, boolean right) {
		root.addOrReplaceChild(name, CubeListBuilder.create().mirror(right)
				.texOffs(30, 32).addBox(-1, 0, -1, 2, 7, 2)
				.texOffs(30, 42).addBox(-2, -1, -2, 4, 3, 4), PartPose.offset(right ? -2.6F : 2.6F, 9, 1))
				.addOrReplaceChild("shin", CubeListBuilder.create().mirror(right)
						.texOffs(38, 32).addBox(-1, 0, -1, 2, 8, 2, new CubeDeformation(-0.01F))
						.texOffs(30, 50).addBox(-1.5F, 7.05F, -3, 3, 1, 4), PartPose.offset(0, 7, 0));
	}

	@Override
	public void setupAnim(OstrichRenderState state) {
		super.setupAnim(state);
		saddle.visible = state.saddled;
		float yaw = Math.clamp(state.yRot, -60, 60) * Mth.DEG_TO_RAD * (1 - state.headDown);
		post.yRot += yaw * 0.4F;
		head.yRot += yaw * 0.6F;
		head.xRot += Math.clamp(state.xRot, -25, 25) * Mth.DEG_TO_RAD * (1 - state.headDown);

		float speed = Math.min(1, state.walkAnimationSpeed);
		float stride = state.walkAnimationPos * 0.55F;
		leftLeg.xRot += Mth.cos(stride) * 0.85F * speed;
		rightLeg.xRot -= Mth.cos(stride) * 0.85F * speed;
		// The foot that comes forward is lifted, knee bent backwards as birds do.
		leftShin.xRot += Math.max(0, -Mth.sin(stride)) * 1.2F * speed;
		rightShin.xRot += Math.max(0, Mth.sin(stride)) * 1.2F * speed;
		body.y += Mth.sin(stride * 2) * 0.6F * speed;
		neck.xRot += (0.1F + Mth.sin(stride * 2) * 0.06F) * speed;
		post.xRot -= 0.1F * speed;

		// Frightened: wings out, neck pulled back, tail up.
		float ruffle = state.ruffled * (0.95F + 0.15F * Mth.sin(state.ageInTicks * 0.9F));
		leftWing.zRot -= ruffle;
		rightWing.zRot += ruffle;
		tail.xRot += 0.8F * state.ruffled;
		neck.xRot -= 0.25F * state.ruffled;

		// Head in the sand, tail in the air.
		body.xRot += 0.35F * state.headDown;
		body.y += 2 * state.headDown;
		neck.xRot += 1.85F * state.headDown;
		post.xRot += 0.75F * state.headDown;
		tail.xRot += (0.5F + 0.25F * Mth.sin(state.ageInTicks * 0.7F)) * state.headDown;

		body.y += SITS * state.sitting;
		sit(leftLeg, leftShin, state.sitting);
		sit(rightLeg, rightShin, state.sitting);
	}

	private static void sit(ModelPart leg, ModelPart shin, float sitting) {
		leg.y += (SITS - 3) * sitting;
		leg.xRot -= 1.35F * sitting;
		shin.xRot += 2.75F * sitting;
	}
}
