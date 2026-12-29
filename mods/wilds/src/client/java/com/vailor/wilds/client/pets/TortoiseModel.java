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

/** A high dome on four posts. Everything else can be put away inside, and the dome itself into the ground. */
public final class TortoiseModel extends PetModel {
	private final ModelPart shell;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart mound;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public TortoiseModel(ModelPart root) {
		super(root);
		shell = root.getChild("shell");
		head = root.getChild("head");
		tail = root.getChild("tail");
		mound = root.getChild("mound");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/home_pets.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("shell", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-6, -4, -6.5F, 12, 4, 13)
				.texOffs(0, 17).addBox(-5, -7, -5.5F, 10, 3, 11)
				.texOffs(0, 31).addBox(-3, -8, -3.5F, 6, 1, 7), PartPose.offset(0, 21, 0));
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(26, 31).addBox(-1.5F, -1.5F, -3, 3, 3, 3)
				.texOffs(38, 31).addBox(-2, -3, -7, 4, 3, 5), PartPose.offset(0, 19, -5.5F));
		root.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(50, 0).addBox(-0.5F, 0, 0, 1, 1, 2), PartPose.offsetAndRotation(0, 19.6F, 6.2F, -0.5F, 0, 0));
		for (int side = -1; side <= 1; side += 2) {
			for (int end = -1; end <= 1; end += 2) {
				root.addOrReplaceChild((side > 0 ? "left_" : "right_") + (end < 0 ? "front_leg" : "hind_leg"), CubeListBuilder.create()
						.texOffs(0, 39).mirror(side < 0).addBox(-1.5F, 0, -1.5F, 3, 4, 3),
						PartPose.offsetAndRotation(side * 4.8F, 20, end * 4.4F, 0, end * side * 0.35F, 0));
			}
		}
		root.addOrReplaceChild("mound", CubeListBuilder.create()
				.texOffs(0, 46).addBox(-7, -1.6F, -7, 14, 2, 14), PartPose.offset(0, 24, 0));
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		PetRenderState hiding = new PetRenderState();
		hiding.posing = true;
		PetRenderState buried = new PetRenderState();
		buried.dugIn = true;
		return Map.of("in its shell", hiding, "dug in", buried);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		boolean buried = state instanceof PetRenderState pet && pet.dugIn;
		mound.visible = buried;
		if (buried || isPosing(state)) {
			shell.y += buried ? 6.5F : 3;
			head.y += buried ? 6 : 2.4F;
			head.z += 4.6F;
			tail.visible = false;
			for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
				leg.visible = !buried;
				leg.y += 1.8F;
				leg.x *= 0.85F;
				leg.z *= 0.85F;
				leg.yScale = 0.5F;
			}
			return;
		}
		tail.visible = true;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			leg.visible = true;
		}
		look(head, state);
		head.xRot = Math.clamp(head.xRot, -0.6F, 0.6F);
		walk(state, 3.5F, leftFront, rightFront, leftHind, rightHind);
		float swing = Mth.sin(state.walkAnimationPos * 0.6662F) * state.walkAnimationSpeed;
		shell.zRot += swing * 0.12F;
		head.z -= 0.8F * Math.abs(swing) + 1.2F * state.bite;
		shell.y += 3 * state.rest;
		head.y += 3.4F * state.rest;
		head.z += state.rest;
		tail.y += 3 * state.rest;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			leg.y += 2.2F * state.rest;
			leg.xRot -= 1.3F * state.rest;
		}
	}
}
