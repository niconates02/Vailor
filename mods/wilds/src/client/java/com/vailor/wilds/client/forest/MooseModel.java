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

/** Stilts for legs, a hump, a drooping nose and a beard. The bull carries two shovels on his head. */
public class MooseModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart antlers;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart saddle;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public MooseModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		antlers = head.getChild("antlers");
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		saddle = body.getChild("saddle");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5.5F, -7, -2, 11, 13, 15)
				.texOffs(116, 0).addBox(-1.5F, -5, 12.6F, 3, 4, 1), PartPose.offset(0, 1, 0));
		// Leaning back, so that its front edge is the hump.
		body.addOrReplaceChild("shoulders", CubeListBuilder.create()
				.texOffs(0, 28).addBox(-6, -7.5F, -6, 12, 15, 12), PartPose.offsetAndRotation(0, -1.2F, -7, -0.15F, 0, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(52, 0).addBox(-3.5F, -5, -9, 7, 9, 11), PartPose.offsetAndRotation(0, -3, -12, -0.05F, 0, 0));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(88, 0).addBox(-3, -4, -7, 6, 7, 8)
				.texOffs(52, 20).addBox(-2.5F, -2.5F, -14, 5, 6, 7)
				.texOffs(76, 20).addBox(-1, 3, -6, 2, 6, 2), PartPose.offsetAndRotation(0, -3, -7, 0.5F, 0, 0));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(108, 20).mirror().addBox(0, -1.5F, -0.5F, 5, 3, 1), PartPose.offsetAndRotation(2.5F, -3, 0, 0, -0.3F, -0.2F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create()
				.texOffs(108, 20).addBox(-5, -1.5F, -0.5F, 5, 3, 1), PartPose.offsetAndRotation(-2.5F, -3, 0, 0, 0.3F, 0.2F));
		PartDefinition antlers = head.addOrReplaceChild("antlers", CubeListBuilder.create(),
				PartPose.offsetAndRotation(0, -4, -2, -0.45F, 0, 0));
		antler(antlers, "left", false);
		antler(antlers, "right", true);
		body.addOrReplaceChild("saddle", CubeListBuilder.create()
				.texOffs(48, 51).addBox(-5.5F, -7, -1, 11, 9, 9, new CubeDeformation(0.4F))
				.texOffs(88, 51).addBox(-4, -9.2F, -1, 8, 3, 8), PartPose.ZERO);
		CubeListBuilder front = CubeListBuilder.create().texOffs(48, 36).addBox(-2, -2, -2, 4, 9, 4)
				.texOffs(64, 36).addBox(-1.5F, 7, -1.5F, 3, 10, 3);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(76, 36).addBox(-2, -4, -2.5F, 4, 10, 5)
				.texOffs(64, 36).addBox(-1.5F, 6, -0.5F, 3, 10, 3);
		legs(root, front, hind, 7, 8, 3.7F, -9, 10);
		return LayerDefinition.create(mesh, 128, 72);
	}

	/** A stem sideways, then a broad blade tilted up with points along its edge. */
	private static void antler(PartDefinition antlers, String name, boolean right) {
		int side = right ? -1 : 1;
		PartDefinition stem = antlers.addOrReplaceChild(name, CubeListBuilder.create().mirror(!right)
				.texOffs(84, 20).addBox(right ? -5 : 0, -1, -1, 5, 2, 2), PartPose.offsetAndRotation(side * 2, 0, 0, 0, 0, -side * 0.3F));
		// Solid plates, so that the palm still shows when it is seen from its edge.
		PartDefinition palm = stem.addOrReplaceChild("palm", CubeListBuilder.create().mirror(!right)
				.texOffs(98, 15).addBox(right ? -3 : 0, -0.5F, -2, 3, 1, 4)
				.texOffs(84, 24).addBox(right ? -8 : 3, -0.5F, -5.5F, 5, 1, 11)
				.texOffs(112, 15).addBox(right ? -3 : 1, -0.5F, -5, 2, 1, 3), PartPose.offsetAndRotation(side * 4, 0, 0, 0.3F, 0, -side * 0.55F));
		palm.addOrReplaceChild("points", CubeListBuilder.create().mirror(!right)
				.texOffs(98, 20).addBox(right ? -3 : 0, -0.5F, -5.5F, 3, 1, 2)
				.texOffs(98, 20).addBox(right ? -3 : 0, -0.5F, -2.5F, 3, 1, 2)
				.texOffs(98, 20).addBox(right ? -3 : 0, -0.5F, 0.5F, 3, 1, 2)
				.texOffs(98, 20).addBox(right ? -3 : 0, -0.5F, 3.5F, 3, 1, 2), PartPose.offsetAndRotation(side * 7.8F, 0, 0, 0, 0, -side * 0.5F));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		antlers.visible = state.variant == 0 && !state.isBaby;
		saddle.visible = state.saddled;
		neck.yRot += Math.clamp(state.yRot, -45, 45) * Mth.DEG_TO_RAD * 0.7F;
		head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.5F;
		walk(state, 1, leftFront, rightFront, leftHind, rightHind);
		neck.xRot += Mth.cos(state.walkAnimationPos * 0.6662F * 2) * 0.04F * state.walkAnimationSpeed;
		leftEar.yRot += Math.max(0, Mth.sin(state.ageInTicks * 0.11F) - 0.85F) * 3;
		rightEar.yRot -= Math.max(0, Mth.sin(state.ageInTicks * 0.08F + 2) - 0.85F) * 3;

		// Long legs, short neck: to reach down it has to spread its front legs.
		neck.xRot += 0.95F * shown.low() + 0.55F * shown.threat();
		neck.y += 2 * shown.low();
		head.xRot += 0.15F * shown.low() + 0.3F * shown.threat();
		body.xRot += 0.18F * shown.low();
		leftFront.zRot -= 0.22F * shown.low();
		rightFront.zRot += 0.22F * shown.low();
		rightFront.xRot += (Mth.sin(state.ageInTicks * 0.5F) * 0.5F - 0.25F) * shown.threat() * (1 - Math.min(1, state.walkAnimationSpeed * 2));
		neck.xRot -= 0.5F * state.bite;
		lieDown(state.rest, 15, 1.5F, body, leftFront, rightFront, leftHind, rightHind);
		leftFront.z += 6 * state.rest;
		rightFront.z += 5 * state.rest;
		leftHind.y -= 2 * state.rest;
		rightHind.y -= 2 * state.rest;
	}
}
