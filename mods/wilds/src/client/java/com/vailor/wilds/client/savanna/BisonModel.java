package com.vailor.wilds.client.savanna;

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

/** A cow at the back and a woolly hill in front, with the head hung low. */
public class BisonModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public BisonModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		tail = body.getChild("tail");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/savanna.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-7, -10, -11, 14, 18, 12)
				.texOffs(52, 0).addBox(-6, -6, 0.5F, 12, 12, 12)
				.texOffs(52, 24).addBox(-5, -13, -9, 10, 3, 10), PartPose.offset(0, 6, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 30).addBox(-4, -4, -7, 8, 9, 8)
				.texOffs(12, 48).addBox(-3, 1, -9, 6, 4, 3)
				.texOffs(32, 37).addBox(-4.5F, -6, -5.5F, 9, 4, 5)
				.texOffs(32, 46).addBox(-2, 5, -6, 4, 5, 3), PartPose.offsetAndRotation(0, 2, -11.5F, 0.2F, 0, 0));
		horn(head, "left_horn", "left_ear", 1);
		horn(head, "right_horn", "right_ear", -1);
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 48).addBox(-0.5F, 0, 0, 1, 7, 1)
				.texOffs(4, 48).addBox(-1, 6, -0.5F, 2, 3, 2), PartPose.offsetAndRotation(0, -4, 12.3F, 0.2F, 0, 0));
		CubeListBuilder front = CubeListBuilder.create().texOffs(64, 37).addBox(-2, 0, -2, 4, 12, 4)
				.texOffs(96, 37).addBox(-2.5F, 0, -2.5F, 5, 6, 5);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(80, 37).addBox(-2, 0, -2, 4, 12, 4);
		legs(root, front, hind, 12, 12, 4, -7, 10);
		return LayerDefinition.create(mesh, 128, 64);
	}

	/** Out to the side and up, as a cow's, only thicker. */
	private static void horn(PartDefinition head, String horn, String ear, int side) {
		head.addOrReplaceChild(horn, CubeListBuilder.create().mirror(side < 0)
				.texOffs(46, 46).addBox(side > 0 ? 0 : -3, -1, -1, 3, 2, 2)
				.texOffs(46, 50).addBox(side > 0 ? 1.5F : -3.5F, -4, -1, 2, 3, 2), PartPose.offset(4 * side, -2, -2.5F));
		head.addOrReplaceChild(ear, CubeListBuilder.create().mirror(side < 0)
				.texOffs(46, 55).addBox(side > 0 ? 0 : -3, 0, 0, 3, 2, 1), PartPose.offsetAndRotation(4 * side, -0.2F, -0.8F, 0, 0, 0.3F * side));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		float low = shown.low();
		head.yRot += Math.clamp(state.yRot, -35, 35) * Mth.DEG_TO_RAD * 0.7F * (1 - low);
		head.xRot += 0.35F * low + 0.45F * shown.threat() - 0.8F * state.bite;
		head.y += 6.5F * low + 2 * shown.threat();
		head.z -= 1.5F * low;
		// Pulls at the grass.
		head.xRot += Mth.sin(state.ageInTicks * 0.25F) * 0.06F * low;
		walk(state, 1, leftFront, rightFront, leftHind, rightHind);
		tail.zRot += Mth.sin(state.ageInTicks * 0.09F) * 0.2F;
		// The tail goes up before it charges.
		tail.xRot += 1.6F * shown.threat();
		float pawing = shown.threat() * Math.max(0, 1 - state.walkAnimationSpeed * 4);
		rightFront.xRot += (0.35F + 0.5F * Mth.sin(state.ageInTicks * 0.55F)) * pawing;
		lieDown(state.rest, 8.5F, 1.45F, body, leftFront, rightFront, leftHind, rightHind);
		head.y -= 2 * state.rest;
	}
}
