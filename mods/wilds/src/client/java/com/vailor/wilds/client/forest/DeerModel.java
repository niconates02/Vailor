package com.vailor.wilds.client.forest;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.forest.Deer;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Fine legs, big ears and a white tail that goes up when it runs. Only a grown stag has antlers. */
public class DeerModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart antlers;
	/** What only the stags of the autumn woods have on their antlers. */
	private final List<ModelPart> more;
	private final ModelPart tail;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public DeerModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		antlers = head.getChild("antlers");
		more = Stream.of("left", "right").map(antlers::getChild)
				.flatMap(beam -> Stream.of(beam.getChild("branch"), beam.getChild("top").getChild("crown"))).toList();
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		tail = body.getChild("tail");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// Deep in the chest, light behind.
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3.5F, -4, -8, 7, 8, 8)
				.texOffs(30, 0).addBox(-3, -4, 0, 6, 7, 9), PartPose.offset(0, 8, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(60, 0).addBox(-2, -9, -2.5F, 4, 11, 5), PartPose.offsetAndRotation(0, -1, -6.5F, 0.45F, 0, 0));
		// Fills the corner between neck and withers.
		neck.addOrReplaceChild("base", CubeListBuilder.create()
				.texOffs(60, 16).addBox(-2.5F, -3, -1, 5, 6, 5), PartPose.rotation(0.55F, 0, 0));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(78, 0).addBox(-2.5F, -4, -4, 5, 5, 6)
				.texOffs(100, 0).addBox(-1.5F, -2, -8, 3, 3, 4), PartPose.offsetAndRotation(0, -8.5F, -0.5F, -0.4F, 0, 0));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(100, 7).mirror().addBox(-1.5F, -4, -0.5F, 3, 4, 1), PartPose.offsetAndRotation(2, -2.8F, 1, 0, -0.25F, 1.05F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create()
				.texOffs(100, 7).addBox(-1.5F, -4, -0.5F, 3, 4, 1), PartPose.offsetAndRotation(-2, -2.8F, 1, 0, 0.25F, -1.05F));
		PartDefinition antlers = head.addOrReplaceChild("antlers", CubeListBuilder.create(), PartPose.offset(0, -4, -1));
		antler(antlers, "left", 1);
		antler(antlers, "right", -1);
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(108, 7).addBox(-1.5F, 0, -0.5F, 3, 5, 1), PartPose.offsetAndRotation(0, -3.5F, 9, 0.25F, 0, 0));
		// Each leg narrows from a shoulder or a thigh to a thin shin.
		CubeListBuilder front = CubeListBuilder.create().texOffs(82, 13).addBox(-1.5F, -2, -1.5F, 3, 5, 3)
				.texOffs(0, 17).addBox(-1, 3, -1, 2, 9, 2);
		CubeListBuilder hind = CubeListBuilder.create().texOffs(96, 13).addBox(-1.5F, -4.5F, -3, 3, 7, 5)
				.texOffs(82, 22).addBox(-1, 2, -1.2F, 2, 4, 3)
				.texOffs(22, 17).addBox(-1, 5, 0.3F, 2, 7, 2);
		legs(root, front, hind, 12, 12, 1.9F, -5.8F, 6.4F);
		return LayerDefinition.create(mesh, 128, 32);
	}

	/** A beam leaning out and back, with three points on its front. Stags of the autumn woods have a crown and a branch more. */
	private static void antler(PartDefinition antlers, String name, int side) {
		PartDefinition beam = antlers.addOrReplaceChild(name, CubeListBuilder.create()
				.texOffs(30, 17).addBox(-0.5F, -6, -0.5F, 1, 6, 1)
				.texOffs(34, 17).addBox(-0.5F, -3, -4, 1, 1, 4), PartPose.offsetAndRotation(side * 1.3F, 0.3F, 0, -0.45F, 0, side * 0.65F));
		PartDefinition top = beam.addOrReplaceChild("top", CubeListBuilder.create()
				.texOffs(30, 17).addBox(-0.5F, -6, -0.5F, 1, 6, 1)
				.texOffs(44, 17).addBox(-0.5F, -3, -3, 1, 1, 3)
				.texOffs(44, 17).addBox(-0.5F, -5.5F, -3, 1, 1, 3), PartPose.offsetAndRotation(0, -5.5F, 0, 0.75F, 0, -side * 0.75F));
		top.addOrReplaceChild("crown", CubeListBuilder.create()
				.texOffs(30, 17).addBox(-0.5F, -6, -0.5F, 1, 6, 1)
				.texOffs(44, 17).addBox(-0.5F, -4, -3, 1, 1, 3), PartPose.offsetAndRotation(0, -5.5F, 0, 0.35F, 0, -side * 0.45F));
		beam.addOrReplaceChild("branch", CubeListBuilder.create()
				.texOffs(30, 17).addBox(-0.5F, -6, -0.5F, 1, 6, 1), PartPose.offsetAndRotation(0, -4, 0, 0.5F, 0, side * 0.7F));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		antlers.visible = !state.isBaby && (state.variant == Deer.STAG || state.variant == Deer.AUTUMN_STAG);
		more.forEach(part -> part.visible = state.variant == Deer.AUTUMN_STAG);
		head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.6F;
		neck.yRot += Math.clamp(state.yRot, -50, 50) * Mth.DEG_TO_RAD * 0.8F;
		walk(state, 1.1F, leftFront, rightFront, leftHind, rightHind);

		float running = Math.clamp((state.walkAnimationSpeed - 0.6F) * 3, 0, 1);
		tail.xRot += 2.3F * running;
		tail.zRot += Mth.sin(state.ageInTicks * 0.5F) * (0.08F + 0.2F * running);
		neck.xRot += 0.25F * running;
		head.xRot -= 0.25F * running;
		float twitch = Math.max(0, Mth.sin(state.ageInTicks * 0.13F) - 0.9F) * 5;
		leftEar.zRot += twitch * 0.5F;
		rightEar.yRot += Math.max(0, Mth.sin(state.ageInTicks * 0.09F + 2) - 0.9F) * 3;

		// Head down to graze, or down with the antlers forward to spar.
		neck.xRot += 1.95F * shown.low() + 0.95F * shown.threat();
		head.xRot += -0.6F * shown.low() + 0.25F * shown.threat();
		neck.y += 3.5F * shown.low();
		neck.xRot += 0.3F * state.bite;
		lieDown(state.rest, 10.6F, 1.5F, body, leftFront, rightFront, leftHind, rightHind);
		// Its legs gathered under it, only the hooves in front.
		leftFront.z += 6 * state.rest;
		rightFront.z += 5 * state.rest;
		leftFront.y += 0.3F * state.rest;
		rightFront.y += 0.3F * state.rest;
		leftHind.y -= 0.8F * state.rest;
		rightHind.y -= 0.8F * state.rest;
		body.xRot -= 0.13F * state.rest;
		neck.xRot += 0.13F * state.rest;
		// A fawn in hiding lays its neck along the ground.
		if (state.isBaby) {
			neck.xRot += 1.1F * state.rest;
			head.xRot -= 0.9F * state.rest;
			neck.y += 0.5F * state.rest;
		}
	}
}
