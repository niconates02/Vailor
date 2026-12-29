package com.vailor.wilds.client.pets;

import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A dome of spines with a pointed face in front. Rolled up it is another shape altogether: a ball, all spines. */
public class HedgehogModel extends PetModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart ball;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public HedgehogModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		ball = root.getChild("ball");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/pets.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3, -3, -3, 6, 4, 6)
				.texOffs(28, 0).addBox(-2, -4, -3, 4, 1, 6)
				.texOffs(36, 10).addBox(-2, -3, -4, 4, 4, 1)
				.texOffs(48, 10).addBox(-2, -2.5F, 3, 4, 3, 1), PartPose.offset(0, 21.7F, 0.5F));
		// Rows of spines across the back, leaning backwards.
		for (int row = 0; row < 4; row++) {
			body.addOrReplaceChild("spines" + row, CubeListBuilder.create()
					.texOffs(0, 13 + 2 * (row % 2)).addBox(-3, -2, 0, 6, 2, 0),
					PartPose.offsetAndRotation(0, row == 0 || row == 3 ? -2.9F : -3.8F, -3.2F + row * 2.1F, row == 3 ? -1.1F : -0.65F, 0, 0));
		}
		for (int side = -1; side <= 1; side += 2) {
			body.addOrReplaceChild(side > 0 ? "left_spines" : "right_spines", CubeListBuilder.create()
					.texOffs(12, 5).mirror(side < 0).addBox(0, -2, -4, 0, 2, 8),
					PartPose.offsetAndRotation(side * 2.9F, -1.9F, 0, 0, 0, side * 0.95F));
		}
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 18).addBox(-2, -2, -2.5F, 4, 4, 3)
				.texOffs(14, 18).addBox(-1, 0, -4.5F, 2, 2, 2)
				.texOffs(22, 18).addBox(-0.5F, -0.2F, -5.2F, 1, 1, 1), PartPose.offset(0, 21, -3.4F));
		for (int side = -1; side <= 1; side += 2) {
			head.addOrReplaceChild(side > 0 ? "left_ear" : "right_ear", CubeListBuilder.create()
					.texOffs(26, 18).mirror(side < 0).addBox(-0.5F, -1, -0.5F, 1, 1, 1), PartPose.offset(side * 1.7F, -1.5F, -1.2F));
			for (int end = -1; end <= 1; end += 2) {
				root.addOrReplaceChild((side > 0 ? "left_" : "right_") + (end < 0 ? "front_leg" : "hind_leg"), CubeListBuilder.create()
						.texOffs(30, 18).mirror(side < 0).addBox(-0.5F, 0, -0.8F, 1, 2, 1), PartPose.offset(side * 1.9F, 22, 0.6F + end * 2.6F));
			}
		}
		PartDefinition ball = root.addOrReplaceChild("ball", CubeListBuilder.create()
				.texOffs(32, 18).addBox(-3, -3, -3, 6, 6, 6)
				.texOffs(48, 0).addBox(-2, -4, -2, 4, 1, 4)
				.texOffs(48, 5).addBox(-2, 3, -2, 4, 1, 4), PartPose.offset(0, 20, 0));
		for (int i = 0; i < 4; i++) {
			// Combs of spines around it, like the lines of longitude.
			ball.addOrReplaceChild("comb" + i, CubeListBuilder.create()
					.texOffs(0, 40).addBox(-5, -5, 0, 10, 10, 0), PartPose.rotation(0, i * Mth.PI / 4, 0));
		}
		ball.addOrReplaceChild("belt", CubeListBuilder.create()
				.texOffs(0, 40).addBox(-5, -5, 0, 10, 10, 0), PartPose.rotation(Mth.HALF_PI, 0, 0));
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		PetRenderState curled = new PetRenderState();
		curled.posing = true;
		return Map.of("curled up", curled);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		boolean curled = isPosing(state);
		ball.visible = curled;
		for (ModelPart part : new ModelPart[] {body, head, leftFront, rightFront, leftHind, rightHind}) {
			part.visible = !curled;
		}
		if (curled) {
			// Breathes, and trembles a little.
			ball.zRot += Mth.sin(state.ageInTicks * 0.9F) * 0.02F;
			ball.y += Mth.sin(state.ageInTicks * 0.12F) * 0.15F;
			return;
		}
		look(head, state);
		walk(state, 1.2F, leftFront, rightFront, leftHind, rightHind);
		body.zRot += Mth.sin(state.walkAnimationPos * 0.66F) * 0.06F * state.walkAnimationSpeed;
		head.xRot += Mth.sin(state.ageInTicks * 0.35F) * 0.05F + 0.4F * state.bite;
		body.y += 1.2F * state.rest;
		head.y += 1.1F * state.rest;
		head.z += 1.4F * state.rest;
		head.xRot += 0.35F * state.rest;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			leg.y -= 1.2F * state.rest;
		}
	}
}
