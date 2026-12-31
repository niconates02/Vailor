package com.vailor.wilds.client.dappled;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Twice the bulk of a duck, under a neck as long as its body. Stretches it out low to hiss, and straight ahead to fly. */
public class GooseModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart rump;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart leftFolded;
	private final ModelPart rightFolded;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public GooseModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		rump = body.getChild("rump");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		leftFolded = body.getChild("left_folded");
		rightFolded = body.getChild("right_folded");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/dappled.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -4, -6.5F, 8, 7, 13), PartPose.offset(0, 17, 0));
		body.addOrReplaceChild("rump", CubeListBuilder.create()
				.texOffs(42, 0).addBox(-2.5F, -1, 0, 5, 3, 5), PartPose.offsetAndRotation(0, -2.4F, 5.6F, 0.25F, 0, 0));
		// Thick where it leaves the breast, thin the rest of the way up.
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(62, 0).addBox(-1.5F, -4, -1.5F, 3, 5, 3)
				.texOffs(74, 0).addBox(-1, -13, -1, 2, 10, 2), PartPose.offsetAndRotation(0, -2.5F, -5, 0.14F, 0, 0));
		neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(82, 0).addBox(-1.5F, -3, -3, 3, 3, 5)
				.texOffs(98, 0).addBox(-1, -1.5F, -6, 2, 1, 3), PartPose.offsetAndRotation(0, -12, 0, -0.14F, 0, 0));
		body.addOrReplaceChild("left_folded", CubeListBuilder.create()
				.texOffs(0, 20).addBox(0, 0, 0, 1, 5, 11), PartPose.offsetAndRotation(3.9F, -3.9F, -4, 0.05F, 0, 0));
		body.addOrReplaceChild("right_folded", CubeListBuilder.create().mirror()
				.texOffs(0, 20).addBox(-1, 0, 0, 1, 5, 11), PartPose.offsetAndRotation(-3.9F, -3.9F, -4, 0.05F, 0, 0));
		body.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(24, 20).addBox(0, -0.5F, 0, 15, 1, 7), PartPose.offset(3.8F, -3, -4));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(24, 20).addBox(-15, -0.5F, 0, 15, 1, 7), PartPose.offset(-3.8F, -3, -4));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(70, 20).addBox(-0.5F, 0, -0.5F, 1, 4, 1)
				.texOffs(76, 20).addBox(-1.5F, 3.01F, -3, 3, 1, 4);
		root.addOrReplaceChild("left_leg", leg, PartPose.offset(2, 20, 0.8F));
		root.addOrReplaceChild("right_leg", leg, PartPose.offset(-2, 20, 0.8F));
		return LayerDefinition.create(mesh, 128, 48);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		float air = shown.airborne();
		boolean spread = air > 0.2F || shown.threat() > 0.2F;
		leftFolded.visible = rightFolded.visible = !spread;
		leftWing.visible = rightWing.visible = spread;
		neck.yRot += Math.clamp(state.yRot, -70, 70) * Mth.DEG_TO_RAD * (1 - air);
		head.xRot += state.xRot * Mth.DEG_TO_RAD * (1 - air);
		float step = Mth.cos(state.walkAnimationPos * 0.8F) * state.walkAnimationSpeed * (1 - air);
		leftLeg.xRot += step + 1.4F * air;
		rightLeg.xRot -= step - 1.4F * air;
		body.zRot += step * 0.1F;
		float beat = Mth.sin(state.ageInTicks * 0.7F) * 0.7F * air;
		leftWing.zRot -= beat + 0.45F * shown.threat();
		rightWing.zRot += beat + 0.45F * shown.threat();
		// Straight ahead in the air, low and forward to hiss, down to graze.
		float bow = 1.4F * air + 1.15F * shown.threat() + 1.85F * shown.low();
		neck.xRot += bow;
		head.xRot -= bow * (1 - 0.55F * shown.low());
		neck.xRot += 0.5F * state.bite;
		body.y += 3 * state.rest;
		leftLeg.y += 3 * state.rest;
		rightLeg.y += 3 * state.rest;
		leftLeg.yScale = rightLeg.yScale = 1 - 0.8F * state.rest;
		// Asleep: neck laid back, head turned round onto its back.
		neck.xRot -= 1.5F * state.rest;
		neck.y -= 0.6F * state.rest;
		neck.z += 1.6F * state.rest;
		head.xRot -= 1.3F * state.rest;
		head.yRot += 2.8F * state.rest;
	}
}
