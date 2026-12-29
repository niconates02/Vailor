package com.vailor.wilds.client.river;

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

/** Stilts, a small body, and a neck in an S that shoots out straight. In the air the neck stays folded and the legs trail. */
public class HeronModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart upperNeck;
	private final ModelPart head;
	private final ModelPart leftFolded;
	private final ModelPart rightFolded;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftTip;
	private final ModelPart rightTip;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;
	private final ModelPart leftShin;
	private final ModelPart rightShin;

	public HeronModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		upperNeck = neck.getChild("upper_neck");
		head = upperNeck.getChild("head");
		leftFolded = body.getChild("left_folded");
		rightFolded = body.getChild("right_folded");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftTip = leftWing.getChild("tip");
		rightTip = rightWing.getChild("tip");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
		leftShin = leftLeg.getChild("shin");
		rightShin = rightLeg.getChild("shin");
	}

	/** Texture positions match art/river.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2, -2, -4, 4, 4, 8)
				.texOffs(24, 0).addBox(-1.5F, -1.5F, 4, 3, 1, 4), PartPose.offsetAndRotation(0, 11.5F, 0, -0.35F, 0, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(38, 0).addBox(-1, -6, -1, 2, 7, 2), PartPose.offsetAndRotation(0, -0.5F, -3.5F, -0.15F, 0, 0));
		PartDefinition upper = neck.addOrReplaceChild("upper_neck", CubeListBuilder.create()
				.texOffs(46, 0).addBox(-1, -5, -1, 2, 6, 2, new CubeDeformation(-0.1F)), PartPose.offsetAndRotation(0, -5.5F, 0, 0.75F, 0, 0));
		upper.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 12).addBox(-1.5F, -2.5F, -3, 3, 3, 4)
				.texOffs(14, 12).addBox(-0.5F, -1.5F, -9, 1, 1, 6)
				.texOffs(28, 12).addBox(-0.5F, -2.1F, 1, 1, 1, 3), PartPose.offsetAndRotation(0, -4.5F, 0, -0.25F, 0, 0));
		body.addOrReplaceChild("left_folded", CubeListBuilder.create()
				.texOffs(74, 0).addBox(0, 0, 0, 1, 4, 9), PartPose.offsetAndRotation(2, -2.2F, -3, -0.05F, 0, -0.08F));
		body.addOrReplaceChild("right_folded", CubeListBuilder.create().mirror()
				.texOffs(74, 0).addBox(-1, 0, 0, 1, 4, 9), PartPose.offsetAndRotation(-2, -2.2F, -3, -0.05F, 0, 0.08F));
		wing(body, "left_wing", 1);
		wing(body, "right_wing", -1);
		leg(root, "left_leg", 1.2F, false);
		leg(root, "right_leg", -1.2F, true);
		return LayerDefinition.create(mesh, 128, 48);
	}

	private static void wing(PartDefinition body, String name, int side) {
		CubeListBuilder inner = CubeListBuilder.create().mirror(side < 0)
				.texOffs(0, 24).addBox(side > 0 ? 0 : -10, 0, -2, 10, 1, 8);
		CubeListBuilder outer = CubeListBuilder.create().mirror(side < 0)
				.texOffs(36, 24).addBox(side > 0 ? 0 : -10, 0, -2, 10, 1, 7, new CubeDeformation(-0.05F));
		body.addOrReplaceChild(name, inner, PartPose.offset(side * 1.8F, -1.8F, -2))
				.addOrReplaceChild("tip", outer, PartPose.offset(side * 10, 0, 0));
	}

	private static void leg(PartDefinition root, String name, float x, boolean right) {
		root.addOrReplaceChild(name, CubeListBuilder.create().mirror(right)
						.texOffs(42, 12).addBox(-0.5F, 0, -0.5F, 1, 6, 1), PartPose.offset(x, 12.5F, 1))
				.addOrReplaceChild("shin", CubeListBuilder.create().mirror(right)
						.texOffs(46, 12).addBox(-0.5F, 0, -0.5F, 1, 6, 1, new CubeDeformation(-0.05F))
						.texOffs(50, 12).addBox(-1, 5, -2.5F, 2, 1, 4, new CubeDeformation(-0.1F)), PartPose.offset(0, 5.7F, 0));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		float air = shown.airborne();
		boolean flying = air > 0.3F;
		leftFolded.visible = rightFolded.visible = !flying;
		leftWing.visible = rightWing.visible = flying;
		float still = 1 - Math.max(shown.low(), state.rest);
		neck.yRot += Math.clamp(state.yRot, -60, 60) * Mth.DEG_TO_RAD * 0.5F * (1 - air);
		head.yRot += Math.clamp(state.yRot, -60, 60) * Mth.DEG_TO_RAD * 0.5F * (1 - air);
		// Each step is placed with care: the knee folds, the head keeps time.
		float step = Mth.cos(state.walkAnimationPos * 0.7F) * Math.min(1, state.walkAnimationSpeed * 1.6F) * (1 - air);
		leftLeg.xRot += 0.7F * step;
		rightLeg.xRot -= 0.7F * step;
		leftShin.xRot += 1.1F * Math.max(0, -step);
		rightShin.xRot += 1.1F * Math.max(0, step);
		neck.xRot += 0.12F * step * still;

		// Waiting: leans out over the water, coiled.
		body.xRot += 0.3F * shown.low();
		neck.xRot += 0.95F * shown.low();
		upperNeck.xRot -= 0.95F * shown.low();
		head.xRot += 0.45F * shown.low();
		// The strike uncoils all of it at once.
		neck.xRot += 0.7F * state.bite;
		upperNeck.xRot += 0.35F * state.bite;
		head.xRot -= 0.1F * state.bite;
		// Swallowing, bill to the sky.
		neck.xRot -= 0.1F * shown.high();
		upperNeck.xRot -= 0.8F * shown.high();
		head.xRot -= 0.9F * shown.high();

		// Asleep on one leg, bill on its chest.
		neck.xRot -= 0.45F * state.rest;
		upperNeck.xRot += 1.1F * state.rest;
		neck.y += 1.5F * state.rest;
		leftLeg.xRot -= 0.9F * state.rest;
		leftShin.xRot += 2.4F * state.rest;
		rightLeg.xRot *= 1 - state.rest;
		rightLeg.x += 0.6F * state.rest;

		body.xRot += 0.35F * air;
		neck.xRot += 0.35F * air;
		upperNeck.xRot -= 1.9F * air;
		head.xRot += 1.55F * air;
		leftLeg.xRot += 1.6F * air;
		rightLeg.xRot += 1.6F * air;
		float beat = Mth.sin(state.ageInTicks * 0.3F);
		leftWing.zRot -= (0.15F + 0.5F * beat) * air;
		rightWing.zRot += (0.15F + 0.5F * beat) * air;
		float late = Mth.sin(state.ageInTicks * 0.3F - 0.7F);
		leftTip.zRot += (0.2F - 0.45F * late) * air;
		rightTip.zRot -= (0.2F - 0.45F * late) * air;
	}
}
