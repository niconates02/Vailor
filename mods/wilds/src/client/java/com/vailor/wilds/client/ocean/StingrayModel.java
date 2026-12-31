package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.ocean.SeaAnimal.Stance;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A flat diamond that flies through the water. Dug in, only its eyes and a hump of sand show. */
public class StingrayModel extends AnimalModel {
	private final ModelPart body;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftTip;
	private final ModelPart rightTip;
	private final ModelPart tail;
	private final ModelPart whip;

	public StingrayModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftTip = leftWing.getChild("tip");
		rightTip = rightWing.getChild("tip");
		tail = body.getChild("tail");
		whip = tail.getChild("whip");
	}

	/** Texture positions match art/ocean.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -1, -8, 8, 2, 15)
				.texOffs(0, 18).addBox(-3, -2, -5, 2, 1, 2)
				.texOffs(0, 18).mirror().addBox(1, -2, -5, 2, 1, 2), PartPose.offset(0, 23, 0));
		// Every step outwards is shorter, which makes it round.
		for (int side = -1; side <= 1; side += 2) {
			boolean left = side > 0;
			PartDefinition wing = body.addOrReplaceChild(left ? "left_wing" : "right_wing", CubeListBuilder.create().mirror(!left)
					.texOffs(46, 0).addBox(left ? 0 : -4, -0.5F, -7, 4, 1, 13), PartPose.offset(side * 4, 0, 0));
			wing.addOrReplaceChild("tip", CubeListBuilder.create().mirror(!left)
					.texOffs(46, 14).addBox(left ? 0 : -3, -0.5F, -5, 3, 1, 10)
					.texOffs(80, 0).addBox(left ? 3 : -5, -0.5F, -3, 2, 1, 6), PartPose.offset(side * 4, 0, 0));
		}
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 24).addBox(-1, -1, 0, 2, 2, 8), PartPose.offset(0, 0, 7));
		tail.addOrReplaceChild("whip", CubeListBuilder.create()
				.texOffs(20, 25).addBox(-0.5F, -0.5F, 0, 1, 1, 10), PartPose.offset(0, 0, 8));
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float buried = OceanRenderState.in(state, Stance.BURIED);
		float effort = (0.25F + 0.45F * Math.min(1, state.walkAnimationSpeed)) * (1 - buried);
		float beat = state.ageInTicks * 0.16F;
		leftWing.zRot -= Mth.sin(beat) * effort;
		rightWing.zRot += Mth.sin(beat) * effort;
		leftTip.zRot -= Mth.sin(beat - 1) * effort * 1.3F;
		rightTip.zRot += Mth.sin(beat - 1) * effort * 1.3F;
		tail.yRot += Mth.sin(state.ageInTicks * 0.08F) * 0.15F * (1 - buried);
		whip.yRot += Mth.sin(state.ageInTicks * 0.08F - 1) * 0.2F * (1 - buried);
		// Stings over its own back.
		tail.xRot += 1.6F * state.bite;
		whip.xRot += 0.9F * state.bite;
		body.y += buried;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		poses.put("dug in", OceanRenderState.posing(Stance.BURIED));
		return poses;
	}
}
