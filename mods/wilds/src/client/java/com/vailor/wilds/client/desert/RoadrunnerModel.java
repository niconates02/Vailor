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

/** All legs and tail. Upright while it looks about, one straight line when it runs. */
public class RoadrunnerModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart crest;
	private final ModelPart tail;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public RoadrunnerModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		crest = head.getChild("crest");
		tail = body.getChild("tail");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/desert.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2, -2, -4, 4, 4, 7), PartPose.offsetAndRotation(0, 16.5F, 0.5F, -0.25F, 0, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(22, 0).addBox(-1, -4, -1, 2, 5, 2), PartPose.offsetAndRotation(0, -1, -3, 0.45F, 0, 0));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(30, 0).addBox(-1.5F, -2, -2.5F, 3, 3, 4)
				.texOffs(44, 0).addBox(-0.5F, -0.9F, -6.5F, 1, 1, 4), PartPose.offsetAndRotation(0, -4, 0, -0.15F, 0, 0));
		head.addOrReplaceChild("crest", CubeListBuilder.create()
				.texOffs(44, 5).addBox(-0.5F, -2, 0, 1, 2, 4), PartPose.offsetAndRotation(0, -1.6F, -1, 0.35F, 0, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 12).addBox(-1.5F, -0.5F, 0, 3, 1, 10), PartPose.offsetAndRotation(0, -1, 2.6F, 0.5F, 0, 0));
		body.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(26, 12).addBox(0, 0, 0, 1, 3, 6), PartPose.offset(1.7F, -1.7F, -2.5F));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(26, 12).addBox(-1, 0, 0, 1, 3, 6), PartPose.offset(-1.7F, -1.7F, -2.5F));
		for (int side = -1; side <= 1; side += 2) {
			root.addOrReplaceChild(side > 0 ? "left_leg" : "right_leg", CubeListBuilder.create().mirror(side < 0)
					.texOffs(40, 12).addBox(-0.5F, 0, -0.5F, 1, 6, 1)
					.texOffs(44, 12).addBox(-1, 5, -2.5F, 2, 1, 4), PartPose.offset(side * 1.2F, 18, 1));
		}
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float high = shown(state).high();
		float run = Math.clamp((state.walkAnimationSpeed - 0.35F) * 2.5F, 0, 1) * (1 - state.rest);
		neck.yRot += Math.clamp(state.yRot, -70, 70) * Mth.DEG_TO_RAD * 0.5F;
		head.yRot += Math.clamp(state.yRot, -70, 70) * Mth.DEG_TO_RAD * 0.5F;
		head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.7F;
		float swing = Mth.cos(state.walkAnimationPos * 0.9F) * 1.15F * Math.min(1, state.walkAnimationSpeed * 1.3F);
		leftLeg.xRot += swing;
		rightLeg.xRot -= swing;

		body.xRot += 0.3F * run;
		neck.xRot += 0.75F * run;
		head.xRot -= 0.95F * run;
		tail.xRot -= 0.5F * run;
		crest.xRot -= 0.35F * run;
		leftWing.yRot += 0.35F * run;
		rightWing.yRot -= 0.35F * run;

		// Standing it raises crest and tail, and lets the tail sink again.
		float perk = Math.max(high, Math.max(0, Mth.sin(state.ageInTicks * 0.05F) - 0.6F) * 2) * (1 - run) * (1 - state.rest);
		tail.xRot += 0.75F * perk;
		crest.xRot += 0.6F * perk;
		neck.xRot += 0.35F * state.bite;
		head.xRot += 0.5F * state.bite;

		// Sinks down over its own legs.
		body.y += 4 * state.rest;
		neck.xRot += 0.2F * state.rest;
		neck.y += 1.5F * state.rest;
		tail.xRot -= 0.35F * state.rest;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		return Map.of("running", DesertRenderState.running(1));
	}
}
