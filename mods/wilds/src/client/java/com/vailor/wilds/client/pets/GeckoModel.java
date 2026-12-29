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

/** Flat, big-eyed, all toes. The renderer turns it to whatever it clings to. */
public final class GeckoModel extends PetModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart tip;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public GeckoModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		tail = body.getChild("tail_base");
		tip = tail.getChild("tip");
		leftFront = body.getChild("left_front_leg");
		rightFront = body.getChild("right_front_leg");
		leftHind = body.getChild("left_hind_leg");
		rightHind = body.getChild("right_hind_leg");
	}

	/** Texture positions match art/home_pets.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-1.5F, -1, -3, 3, 2, 6), PartPose.offset(0, 22.6F, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(18, 0).addBox(-1.5F, -1, -4, 3, 2, 4), PartPose.offset(0, -0.2F, -2.8F));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			head.addOrReplaceChild(name + "eye", CubeListBuilder.create().texOffs(18, 8).mirror(side < 0)
					.addBox(-0.5F, -0.5F, -0.5F, 1, 1, 1), PartPose.offset(side * 1.4F, -0.9F, -2.1F));
			for (int end = -1; end <= 1; end += 2) {
				body.addOrReplaceChild(name + (end < 0 ? "front_leg" : "hind_leg"), CubeListBuilder.create()
						.texOffs(0, 8).mirror(side < 0).addBox(side > 0 ? 0 : -3, -0.5F, -0.5F, 3, 1, 1)
						.texOffs(8, 8).mirror(side < 0).addBox(side > 0 ? 2 : -4, 0.55F, -1.5F, 2, 0, 3),
						PartPose.offsetAndRotation(side * 1.2F, 0.5F, end * 2.2F, 0, side * end * -0.5F, side * 0.12F));
			}
		}
		PartDefinition tail = body.addOrReplaceChild("tail_base", CubeListBuilder.create()
				.texOffs(32, 0).addBox(-1, -0.5F, 0, 2, 1, 3), PartPose.offset(0, 0.3F, 2.8F));
		tail.addOrReplaceChild("tip", CubeListBuilder.create()
				.texOffs(42, 0).addBox(-0.5F, -0.5F, 0, 1, 1, 4), PartPose.offset(0, 0, 2.7F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		head.xRot = Math.clamp(head.xRot, -0.5F, 0.3F) + 0.3F * state.bite;
		float step = state.walkAnimationPos * 1.6F;
		float speed = Math.min(1, state.walkAnimationSpeed * 2);
		// It wriggles: the body bends towards the feet that reach forward.
		float swing = Mth.sin(step) * speed;
		body.yRot += swing * 0.14F;
		head.yRot -= swing * 0.14F;
		leftFront.yRot += swing * 0.6F;
		rightFront.yRot += swing * 0.6F;
		leftHind.yRot -= swing * 0.6F;
		rightHind.yRot -= swing * 0.6F;
		tail.yRot += Mth.sin(step + 1) * speed * 0.4F + Mth.sin(state.ageInTicks * 0.08F) * (0.15F + 0.4F * state.cheer);
		tip.yRot += Mth.sin(step) * speed * 0.5F + Mth.sin(state.ageInTicks * 0.08F - 0.8F) * 0.25F;
		body.y += 0.4F * state.rest;
		tail.yRot += 0.7F * state.rest;
		tip.yRot += 0.8F * state.rest;
	}
}
