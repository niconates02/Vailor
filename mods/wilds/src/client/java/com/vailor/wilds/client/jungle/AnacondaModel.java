package com.vailor.wilds.client.jungle;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.pets.PetModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A thick rope in nine parts, widest in the middle. It ripples, lies in loops, and winds round what it holds. */
public class AnacondaModel extends PetModel {
	private static final int[] WIDTH = {4, 5, 6, 7, 7, 6, 5, 4, 2};
	private static final int[] HEIGHT = {3, 4, 5, 5, 5, 5, 4, 3, 2};
	/** Where each part's box starts on the texture. */
	static final int[][] AT = {{0, 14}, {28, 14}, {58, 14}, {0, 30}, {34, 30}, {68, 30}, {0, 46}, {30, 46}, {58, 46}};
	private static final int LENGTH = 8;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart front;
	private final ModelPart[] parts = new ModelPart[WIDTH.length];

	public AnacondaModel(ModelPart root) {
		super(root);
		front = root.getChild("front");
		head = front.getChild("head");
		jaw = head.getChild("jaw");
		ModelPart part = front;
		for (int i = 0; i < parts.length; i++) {
			part = part.getChild("part" + i);
			parts[i] = part;
		}
	}

	/** Texture positions match art/jungle.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition front = root.addOrReplaceChild("front", CubeListBuilder.create(), PartPose.offset(0, 24, -26));
		PartDefinition head = front.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3, -2, -7, 6, 2, 8)
				.texOffs(28, 0).addBox(-2, -2, -9, 4, 2, 2)
				.texOffs(40, 0).addBox(1.5F, -3, -5, 1, 1, 2)
				.texOffs(40, 0).mirror().addBox(-2.5F, -3, -5, 1, 1, 2), PartPose.offset(0, -2, 0));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(48, 0).addBox(-2.5F, 0, -8, 5, 1, 8), PartPose.offset(0, 0, 0));
		PartDefinition part = front;
		for (int i = 0; i < WIDTH.length; i++) {
			part = part.addOrReplaceChild("part" + i, CubeListBuilder.create().texOffs(AT[i][0], AT[i][1])
					.addBox(-WIDTH[i] / 2F, -HEIGHT[i], -0.5F, WIDTH[i], HEIGHT[i], LENGTH + 1),
					PartPose.offset(0, 0, i == 0 ? 0 : LENGTH));
		}
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		head.xRot -= 0.7F * state.bite;
		jaw.xRot += 0.9F * state.bite;
		if (state.holding) {
			coil(state);
			return;
		}
		float alert = 1 - state.rest;
		float speed = 0.25F + 0.6F * Math.min(1, state.walkAnimationSpeed);
		float phase = state.walkAnimationPos * 0.5F + state.ageInTicks * 0.02F;
		float heading = 0;
		float headings = 0;
		for (int i = 0; i < parts.length; i++) {
			parts[i].yRot = Mth.sin(phase - i * 0.9F) * (0.35F + 0.35F * speed) * alert;
			heading += parts[i].yRot;
			headings += heading;
		}
		// On average it lies along the way it faces.
		front.yRot = -headings / parts.length;
		head.yRot -= front.yRot * 0.7F;
		// Asleep it lies in a ring with its neck bent back and its head on top.
		front.z += 32 * state.rest;
		front.x += 5 * state.rest;
		for (int i = 2; i < parts.length; i++) {
			parts[i].yRot += 0.95F * state.rest;
		}
		front.y -= 4.5F * state.rest;
		parts[0].xRot -= 0.5F * state.rest;
		parts[0].yRot += 2.7F * state.rest;
		parts[1].xRot += 0.5F * state.rest;
	}

	/** Rings around the victim, which the kit holds just in front of its head. They tighten in waves. */
	private void coil(AnimalRenderState state) {
		float squeeze = Mth.sin(state.ageInTicks * 0.35F) * 0.04F;
		front.z = -13.3F;
		front.x = 5.8F;
		front.y = 14;
		front.yRot = -0.4F;
		for (int i = 0; i < parts.length; i++) {
			parts[i].yRot = -0.92F - squeeze;
			parts[i].xRot = i < 7 ? -0.1F : 0;
		}
	}
}
