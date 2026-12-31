package com.vailor.wilds.client.forest;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.forest.Squirrel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A small fox-like head on a short body, and a tail as big as the rest. Turns as a whole to lie against a trunk. */
public class SquirrelModel extends GestureModel {
	private final ModelPart all;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart plume;
	private final ModelPart plain;
	private final ModelPart bushy;
	private final ModelPart nut;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public SquirrelModel(ModelPart root) {
		super(root);
		all = root.getChild("all");
		body = all.getChild("body");
		head = body.getChild("head");
		tail = body.getChild("tail");
		plume = tail.getChild("plume");
		plain = plume.getChild("plain");
		bushy = plume.getChild("bushy");
		nut = body.getChild("nut");
		leftFront = body.getChild("left_front_leg");
		rightFront = body.getChild("right_front_leg");
		leftHind = all.getChild("left_hind_leg");
		rightHind = all.getChild("right_hind_leg");
	}

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition all = mesh.getRoot().addOrReplaceChild("all", CubeListBuilder.create(), PartPose.offset(0, 21, 0));
		// Turns about the hips, to sit up.
		PartDefinition body = all.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2, -4, -6, 4, 4, 7), PartPose.offset(0, 0.5F, 3));
		body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(22, 0).addBox(-2, -3, -4, 4, 4, 4, new CubeDeformation(0.05F))
				.texOffs(38, 0).addBox(-1, -1, -5, 2, 2, 1)
				.texOffs(38, 4).addBox(-2, -4, -2, 1, 1, 1)
				.texOffs(38, 4).mirror().addBox(1, -4, -2, 1, 1, 1), PartPose.offset(0, -3, -5));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 11).addBox(-1.5F, -1.5F, 0, 3, 3, 4), PartPose.offsetAndRotation(0, -2.4F, 0.4F, 0.7F, 0, 0));
		PartDefinition plume = tail.addOrReplaceChild("plume", CubeListBuilder.create(), PartPose.offsetAndRotation(0, 0, 3, 0.75F, 0, 0));
		plume.addOrReplaceChild("plain", CubeListBuilder.create().texOffs(14, 11).addBox(-2, -2, 0, 4, 4, 7), PartPose.ZERO);
		plume.addOrReplaceChild("bushy", CubeListBuilder.create().texOffs(36, 16).addBox(-3, -2.5F, -0.5F, 6, 5, 8), PartPose.ZERO);
		body.addOrReplaceChild("nut", CubeListBuilder.create()
				.texOffs(36, 11).addBox(-1, -1, -1, 2, 2, 2), PartPose.offset(0, 1.6F, -5.6F));
		CubeListBuilder front = CubeListBuilder.create().texOffs(44, 0).addBox(-0.5F, -0.5F, -0.5F, 1, 3, 1);
		body.addOrReplaceChild("left_front_leg", front, PartPose.offset(1.4F, 0, -5));
		body.addOrReplaceChild("right_front_leg", front, PartPose.offset(-1.4F, 0, -5));
		CubeListBuilder hind = CubeListBuilder.create().texOffs(48, 0).addBox(-0.5F, 0, -1, 1, 3, 2);
		all.addOrReplaceChild("left_hind_leg", hind, PartPose.offset(1.6F, 0, 3));
		all.addOrReplaceChild("right_hind_leg", hind, PartPose.offset(-1.6F, 0, 3));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		bushy.visible = state.variant == Squirrel.AUTUMN;
		plain.visible = !bushy.visible;
		Gestures.Shown shown = shown(state);
		float down = Math.min(shown.low(), shown.airborne());
		float hold = Math.min(1, shown.high() + down);
		float dig = shown.low() - down;
		float sit = shown.threat();
		float leap = shown.airborne() * (1 - hold);

		// Belly to the bark. To come down it turns round on the spot.
		all.xRot -= Mth.HALF_PI * hold;
		all.zRot += Mth.PI * down;
		all.y -= 1.5F * hold;
		if (hold > 0.5F) {
			head.xRot -= 0.05F;
			head.yRot += Mth.sin(state.ageInTicks * 0.11F + state.phase) * 0.5F;
			float reach = Mth.sin(state.ageInTicks * 1.1F) * 0.5F * Math.min(1, state.walkAnimationSpeed * 4);
			leftFront.xRot += reach;
			rightFront.xRot -= reach;
		} else {
			look(head, state);
		}

		// On a trunk the tail follows the bark.
		tail.xRot -= 0.35F * hold;
		plume.xRot -= 0.75F * hold;

		// It does not walk, it bounds.
		float pace = Math.min(1, state.walkAnimationSpeed) * (1 - hold) * (1 - sit);
		float bound = Mth.cos(state.walkAnimationPos * 0.8F);
		leftFront.xRot += bound * pace + 0.9F * leap;
		rightFront.xRot += (bound * 0.9F + 0.1F) * pace + 0.9F * leap;
		leftHind.xRot -= bound * pace - 0.9F * leap;
		rightHind.xRot -= (bound * 0.9F + 0.1F) * pace - 0.9F * leap;
		body.xRot += bound * 0.12F * pace;

		tail.xRot += Mth.sin(state.ageInTicks * 0.09F + state.phase) * 0.06F - 0.4F * pace - 0.45F * leap;
		plume.xRot -= 0.55F * pace + 0.5F * leap;
		// A flick now and then.
		plume.xRot += Math.max(0, Mth.sin(state.ageInTicks * 0.05F + state.phase) - 0.9F) * 6 * Mth.sin(state.ageInTicks * 1.6F) * 0.6F;

		// Up on its haunches with a nut in its paws.
		nut.visible = sit > 0.4F;
		body.xRot -= 0.95F * sit;
		head.xRot += (0.85F + Mth.sin(state.ageInTicks * 1.4F) * 0.06F) * sit;
		tail.xRot += 0.75F * sit;
		leftFront.xRot -= 0.35F * sit;
		rightFront.xRot -= 0.35F * sit;
		leftFront.zRot += 0.35F * sit;
		rightFront.zRot -= 0.35F * sit;

		float scrape = Mth.sin(state.ageInTicks * 1.3F) * 0.7F * dig;
		body.xRot += 0.25F * dig;
		head.xRot += 0.45F * dig;
		leftFront.xRot -= 0.4F * dig + scrape;
		rightFront.xRot -= 0.4F * dig - scrape;

		// Asleep: the tail over its back like a blanket.
		plume.xRot += 1.1F * state.rest;
		head.xRot += 0.4F * state.rest;
	}
}
