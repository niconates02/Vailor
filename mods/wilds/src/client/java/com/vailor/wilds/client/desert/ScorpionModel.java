package com.vailor.wilds.client.desert;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Low and wide on eight legs, claws in front, and a tail that curls over its back. */
public class ScorpionModel extends GestureModel {
	private static final int LEGS = 4;
	private static final int LINKS = 4;
	private final ModelPart body;
	private final ModelPart leftClaw;
	private final ModelPart rightClaw;
	private final ModelPart[] leftLegs = new ModelPart[LEGS];
	private final ModelPart[] rightLegs = new ModelPart[LEGS];
	private final ModelPart[] tail = new ModelPart[LINKS];
	private final ModelPart sting;

	public ScorpionModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		leftClaw = body.getChild("left_claw");
		rightClaw = body.getChild("right_claw");
		for (int i = 0; i < LEGS; i++) {
			leftLegs[i] = body.getChild("left_leg_" + i);
			rightLegs[i] = body.getChild("right_leg_" + i);
		}
		ModelPart link = body;
		for (int i = 0; i < LINKS; i++) {
			tail[i] = link.getChild("tail_" + i);
			link = tail[i];
		}
		sting = link.getChild("sting");
	}

	/** Texture positions match art/desert.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2, -1, -3, 4, 2, 6)
				.texOffs(20, 0).addBox(-1.5F, -0.8F, -5, 3, 2, 2), PartPose.offset(0, 22, 0));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left" : "right";
			body.addOrReplaceChild(name + "_claw", CubeListBuilder.create().mirror(side < 0)
							.texOffs(30, 0).addBox(-0.5F, -0.5F, -3, 1, 1, 3)
							.texOffs(38, 0).addBox(side > 0 ? -1.5F : -0.5F, -1, -6, 2, 2, 3),
					PartPose.offsetAndRotation(side * 1.8F, 0.2F, -3.5F, 0, side * -0.55F, 0));
			for (int i = 0; i < LEGS; i++) {
				body.addOrReplaceChild(name + "_leg_" + i, CubeListBuilder.create().mirror(side < 0)
								.texOffs(20, 4).addBox(side > 0 ? 0 : -4, 0, -0.5F, 4, 1, 1),
						PartPose.offsetAndRotation(side * 1.8F, 0, -2 + 1.4F * i, 0, side * (0.5F - 0.33F * i), side * 0.3F));
			}
		}
		PartDefinition link = body;
		for (int i = 0; i < LINKS; i++) {
			link = link.addOrReplaceChild("tail_" + i, CubeListBuilder.create()
							.texOffs(i < 2 ? 0 : 10, 8).addBox(-1, -1, 0, 2, i < 2 ? 2 : 1, 3),
					PartPose.offsetAndRotation(0, i == 0 ? 0 : -0.1F, i == 0 ? 2.6F : 2.7F, i == 0 ? 0.55F : 0.6F, 0, 0));
		}
		link.addOrReplaceChild("sting", CubeListBuilder.create()
				.texOffs(20, 8).addBox(-1, -1.2F, 0, 2, 2, 2)
				.texOffs(28, 8).addBox(-0.5F, -0.6F, 2, 1, 1, 1), PartPose.offsetAndRotation(0, -0.2F, 2.7F, 0.7F, 0, 0));
		return LayerDefinition.create(mesh, 48, 16);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float threat = shown(state).threat();
		float speed = Math.min(1, state.walkAnimationSpeed * 2);
		for (int i = 0; i < LEGS; i++) {
			float step = Mth.cos(state.walkAnimationPos * 2.4F + i * Mth.HALF_PI) * 0.5F * speed;
			float lift = Math.max(0, Mth.sin(state.walkAnimationPos * 2.4F + i * Mth.HALF_PI)) * 0.4F * speed;
			leftLegs[i].yRot += step;
			rightLegs[i].yRot += step;
			leftLegs[i].zRot -= lift;
			rightLegs[i].zRot += lift;
		}
		float sway = Mth.sin(state.ageInTicks * 0.08F) * 0.05F;
		for (ModelPart link : tail) {
			// Flat behind it at rest, high and tight when it warns, over its head when it stings.
			link.xRot += 0.12F * threat - 0.55F * state.rest + 0.16F * state.bite;
			link.yRot += sway * (1 - state.rest);
		}
		tail[0].xRot -= 0.12F * state.rest;
		sting.xRot -= 0.5F * state.rest;
		sting.yRot += Mth.sin(state.ageInTicks * 0.9F) * 0.15F * threat;
		body.xRot -= 0.18F * threat;
		body.y -= 0.6F * threat;
		body.y += 1.3F * state.rest;
		leftClaw.yRot += 0.35F * state.rest - 0.3F * threat;
		rightClaw.yRot -= 0.35F * state.rest - 0.3F * threat;
		leftClaw.xRot -= 0.5F * threat;
		rightClaw.xRot -= 0.5F * threat;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		return Map.of("tail up", DesertRenderState.threatening());
	}
}
