package com.vailor.wilds.client.forest;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A hump over the shoulders, a dished face and flat feet. The front legs hang on the body, which rears up about the hips. */
public class BearModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart saddle;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public BearModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		saddle = body.getChild("saddle");
		leftFront = body.getChild("left_front_leg");
		rightFront = body.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-6.5F, -9, -8, 13, 12, 14)
				.texOffs(102, 17).addBox(-1.5F, -7, 5.5F, 3, 3, 2), PartPose.offset(0, 12, 7));
		// Leaning back, so that its front edge is the hump and the back slopes down from there.
		body.addOrReplaceChild("shoulders", CubeListBuilder.create()
				.texOffs(0, 26).addBox(-7, -7, -6.5F, 14, 14, 13), PartPose.offsetAndRotation(0, -3.5F, -12.5F, -0.16F, 0, 0));
		body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(54, 0).addBox(-5, -5, -5, 10, 10, 7), PartPose.offsetAndRotation(0, -3, -18, 0.3F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(88, 0).addBox(-4.5F, -4.5F, -6, 9, 9, 7)
				.texOffs(54, 17).addBox(-2.5F, -0.5F, -10, 5, 4, 5)
				.texOffs(92, 17).addBox(-5.5F, -6.5F, -2.5F, 3, 3, 2)
				.texOffs(92, 17).mirror().addBox(2.5F, -6.5F, -2.5F, 3, 3, 2), PartPose.offset(0, -2.5F, -20.5F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(74, 17).addBox(-2, 0, -4, 4, 1, 5), PartPose.offset(0, 3.5F, -5.5F));
		body.addOrReplaceChild("saddle", CubeListBuilder.create()
				.texOffs(0, 54).addBox(-6.5F, -9, -6, 13, 8, 10, new CubeDeformation(0.4F))
				.texOffs(46, 54).addBox(-4.5F, -12, -5, 9, 3, 8), PartPose.ZERO);
		CubeListBuilder front = CubeListBuilder.create().texOffs(54, 27).addBox(-2.5F, -2, -2.5F, 5, 11, 5)
				.texOffs(74, 27).addBox(-3, 8, -3.5F, 6, 2, 6);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(98, 27).addBox(-3, -4, -3.5F, 6, 9, 7)
				.texOffs(74, 36).addBox(-2.5F, 4, -2, 5, 5, 5)
				.texOffs(74, 27).addBox(-3, 8, -3, 6, 2, 6);
		body.addOrReplaceChild("left_front_leg", front, PartPose.offset(4.4F, 2, -14.5F));
		body.addOrReplaceChild("right_front_leg", front, PartPose.offset(-4.4F, 2, -14.5F));
		root.addOrReplaceChild("left_hind_leg", hind, PartPose.offset(4.2F, 14, 8));
		root.addOrReplaceChild("right_hind_leg", hind, PartPose.offset(-4.2F, 14, 8));
		return LayerDefinition.create(mesh, 128, 72);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		saddle.visible = state.saddled;
		look(head, state);
		walk(state, 0.9F, leftFront, rightFront, leftHind, rightHind);
		body.zRot += Mth.cos(state.walkAnimationPos * 0.6662F) * 0.05F * state.walkAnimationSpeed;

		// Upright on its hind legs, to look bigger or to reach a nest.
		float upright = Math.max(shown.threat(), shown.high());
		body.xRot -= 1.15F * upright;
		body.y += 1.5F * upright;
		head.xRot += (1.15F - 0.7F * shown.high()) * upright;
		head.z += 1.5F * upright;
		float paw = Mth.sin(state.ageInTicks * 0.35F) * 0.25F;
		leftFront.xRot += (0.35F - paw - 0.9F * shown.high()) * upright;
		rightFront.xRot += (0.35F + paw - 0.9F * shown.high()) * upright;
		leftHind.xRot -= 0.1F * upright;
		rightHind.xRot -= 0.1F * upright;

		// Nose to the water.
		body.xRot += 0.12F * shown.low();
		head.xRot += 0.75F * shown.low();
		head.y += 3 * shown.low();
		leftFront.y -= 1.8F * shown.low();
		rightFront.y -= 1.8F * shown.low();
		leftFront.xRot -= 0.12F * shown.low();
		rightFront.xRot -= 0.12F * shown.low();
		head.z -= 1.5F * shown.low();
		float gape = 0.6F * shown.threat() + 0.7F * state.bite;
		jaw.xRot += gape;
		head.xRot -= gape * 0.25F;
		rightFront.xRot -= 1.3F * state.bite * (1 - state.rest);

		float rest = state.rest;
		body.y += 8.5F * rest;
		leftHind.y += 6.5F * rest;
		rightHind.y += 6.5F * rest;
		leftHind.xRot -= 1.4F * rest;
		rightHind.xRot -= 1.4F * rest;
		leftFront.xRot -= 1.45F * rest;
		rightFront.xRot -= 1.45F * rest;
		leftFront.y -= 2.4F * rest;
		rightFront.y -= 2.4F * rest;
		head.y += 1.2F * rest;
	}
}
