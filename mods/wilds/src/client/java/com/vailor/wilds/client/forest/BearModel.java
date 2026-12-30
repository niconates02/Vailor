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
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public BearModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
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
				.texOffs(0, 0).addBox(-7, -7, -8, 14, 11, 14)
				.texOffs(106, 4).addBox(-1.5F, -6, 5.5F, 3, 3, 1), PartPose.offset(0, 12, 7));
		body.addOrReplaceChild("shoulders", CubeListBuilder.create()
				.texOffs(56, 0).addBox(-6.5F, -5.5F, -6, 13, 11, 12), PartPose.offset(0, -2, -14));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 25).addBox(-3.5F, -3, -4, 7, 7, 7)
				.texOffs(28, 25).addBox(-2.5F, 1, -7.5F, 5, 2, 4)
				.texOffs(106, 0).addBox(-4.5F, -4.5F, -2, 3, 3, 1)
				.texOffs(106, 0).mirror().addBox(1.5F, -4.5F, -2, 3, 3, 1), PartPose.offset(0, -2, -22));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(28, 31).addBox(-2.5F, 0, -3.5F, 5, 1, 4), PartPose.offset(0, 3, -4));
		CubeListBuilder front = CubeListBuilder.create().texOffs(56, 25).addBox(-2.5F, 0, -3, 5, 10, 6);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(78, 25).addBox(-2.5F, 0, -4, 5, 10, 8);
		body.addOrReplaceChild("left_front_leg", front, PartPose.offset(3.9F, 2, -15));
		body.addOrReplaceChild("right_front_leg", front, PartPose.offset(-3.9F, 2, -15));
		root.addOrReplaceChild("left_hind_leg", hind, PartPose.offset(4.4F, 14, 8));
		root.addOrReplaceChild("right_hind_leg", hind, PartPose.offset(-4.4F, 14, 8));
		return LayerDefinition.create(mesh, 128, 64);
	}

	/** The spiked plates: the same parts in the same places, so that they move with the bear. */
	public static LayerDefinition createArmour() {
		CubeDeformation loose = new CubeDeformation(0.5F);
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder rump = CubeListBuilder.create().texOffs(0, 0).addBox(-7, -7, -8, 14, 6, 14, loose);
		spike(rump, -4.5F, -7.5F, -5);
		spike(rump, 4.5F, -7.5F, -5);
		spike(rump, 0, -7.5F, -1.5F);
		spike(rump, -4.5F, -7.5F, 2);
		spike(rump, 4.5F, -7.5F, 2);
		PartDefinition body = root.addOrReplaceChild("body", rump, PartPose.offset(0, 12, 7));
		CubeListBuilder front = CubeListBuilder.create().texOffs(56, 0).addBox(-6.5F, -5.5F, -6, 13, 8, 12, new CubeDeformation(0.7F));
		spike(front, -4, -6.2F, -3);
		spike(front, 4, -6.2F, -3);
		spike(front, 0, -6.2F, 0.5F);
		spike(front, -4, -6.2F, 4);
		spike(front, 4, -6.2F, 4);
		body.addOrReplaceChild("shoulders", front, PartPose.offset(0, -2, -14));
		CubeListBuilder helmet = CubeListBuilder.create().texOffs(0, 20).addBox(-3.5F, -3, -4, 7, 2, 7, new CubeDeformation(0.4F));
		spike(helmet, 0, -3.4F, -1.5F);
		PartDefinition head = body.addOrReplaceChild("head", helmet, PartPose.offset(0, -2, -22));
		head.addOrReplaceChild("jaw", CubeListBuilder.create(), PartPose.offset(0, 3, -4));
		CubeListBuilder shin = CubeListBuilder.create().texOffs(28, 20).addBox(-2.5F, 4, -3, 5, 4, 6, new CubeDeformation(0.4F));
		body.addOrReplaceChild("left_front_leg", shin, PartPose.offset(3.9F, 2, -15));
		body.addOrReplaceChild("right_front_leg", shin, PartPose.offset(-3.9F, 2, -15));
		root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create(), PartPose.offset(4.4F, 14, 8));
		root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create(), PartPose.offset(-4.4F, 14, 8));
		return LayerDefinition.create(mesh, 128, 64);
	}

	/** Upright on a plate whose top is at y. */
	private static void spike(CubeListBuilder on, float x, float y, float z) {
		on.texOffs(50, 20).addBox(x - 1, y - 2, z - 1, 2, 2, 2).texOffs(58, 20).addBox(x - 0.5F, y - 4, z - 0.5F, 1, 2, 1);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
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
		body.y += 7.5F * rest;
		leftHind.y += 6 * rest;
		rightHind.y += 6 * rest;
		leftHind.xRot -= 1.4F * rest;
		rightHind.xRot -= 1.4F * rest;
		leftFront.xRot -= 1.45F * rest;
		rightFront.xRot -= 1.45F * rest;
		leftFront.y -= 0.6F * rest;
		rightFront.y -= 0.6F * rest;
		head.y += 1.5F * rest;
	}
}
