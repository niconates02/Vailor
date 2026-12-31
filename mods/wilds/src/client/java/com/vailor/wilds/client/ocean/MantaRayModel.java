package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A wide, slow glider. Its wings bend in three places and narrow at each. */
public class MantaRayModel extends AnimalModel {
	private final ModelPart body;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftTip;
	private final ModelPart rightTip;
	private final ModelPart leftEnd;
	private final ModelPart rightEnd;
	private final ModelPart leftLobe;
	private final ModelPart rightLobe;
	private final ModelPart tail;
	private final ModelPart whip;

	public MantaRayModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftTip = leftWing.getChild("tip");
		rightTip = rightWing.getChild("tip");
		leftEnd = leftTip.getChild("end");
		rightEnd = rightTip.getChild("end");
		leftLobe = body.getChild("left_lobe");
		rightLobe = body.getChild("right_lobe");
		tail = body.getChild("tail");
		whip = tail.getChild("whip");
	}

	/** Texture positions match art/open_sea.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-8, -3, -10, 16, 5, 20)
				.texOffs(72, 0).addBox(-7, -2.5F, -14, 14, 4, 4), PartPose.offset(0, 18, 0));
		for (int side = -1; side <= 1; side += 2) {
			boolean left = side > 0;
			PartDefinition wing = body.addOrReplaceChild(left ? "left_wing" : "right_wing", CubeListBuilder.create().mirror(!left)
					.texOffs(0, 25).addBox(left ? 0 : -16, -1, 0, 16, 2, 17), PartPose.offsetAndRotation(side * 7, -0.6F, -9, 0, side * -0.22F, 0));
			PartDefinition tip = wing.addOrReplaceChild("tip", CubeListBuilder.create().mirror(!left)
					.texOffs(0, 44).addBox(left ? 0 : -11, -0.5F, 0, 11, 1, 9), PartPose.offsetAndRotation(side * 15.5F, 0, 0.6F, 0, side * -0.24F, 0));
			tip.addOrReplaceChild("end", CubeListBuilder.create().mirror(!left)
					.texOffs(42, 44).addBox(left ? 0 : -8, -0.5F, 0, 8, 1, 5, new CubeDeformation(-0.1F)), PartPose.offsetAndRotation(side * 10.5F, 0, 0.5F, 0, side * -0.2F, 0));
			body.addOrReplaceChild(left ? "left_lobe" : "right_lobe", CubeListBuilder.create().mirror(!left)
					.texOffs(72, 8).addBox(-1, -1.5F, -6, 2, 3, 7), PartPose.offsetAndRotation(side * 5.8F, -0.2F, -14, 0.12F, side * 0.16F, 0));
		}
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(72, 18).addBox(-3, -1.5F, -1, 6, 3, 7), PartPose.offset(0, -0.6F, 10));
		tail.addOrReplaceChild("whip", CubeListBuilder.create()
				.texOffs(66, 28).addBox(-0.5F, -0.5F, -1, 1, 1, 22), PartPose.offset(0, 0, 6));
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float effort = 0.22F + 0.25F * Math.min(1, state.walkAnimationSpeed);
		float beat = state.ageInTicks * 0.1F + state.phase;
		float lift = Mth.sin(beat) * effort;
		float bend = Mth.sin(beat - 1) * effort * 1.2F;
		leftWing.zRot -= lift;
		rightWing.zRot += lift;
		leftTip.zRot -= bend;
		rightTip.zRot += bend;
		float flick = Mth.sin(beat - 1.8F) * effort * 0.8F;
		leftEnd.zRot -= flick;
		rightEnd.zRot += flick;
		// The body rides down as the wings go up.
		body.y += lift * 4;
		tail.xRot += Mth.sin(beat - 1.6F) * 0.08F;
		whip.xRot += Mth.sin(beat - 2.4F) * 0.1F;
		whip.yRot += Mth.sin(state.ageInTicks * 0.05F + state.phase) * 0.12F;
		// Rolled together on the way, spread like a funnel to feed.
		float feeding = OpenSeaRenderState.of(state).feeding;
		leftLobe.yRot -= 0.45F * feeding;
		rightLobe.yRot += 0.45F * feeding;
		leftLobe.xRot += 0.3F * feeding;
		rightLobe.xRot += 0.3F * feeding;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		OpenSeaRenderState feeding = new OpenSeaRenderState();
		feeding.feeding = 1;
		feeding.ageInTicks = 45;
		feeding.walkAnimationSpeed = 0.8F;
		poses.put("feeding, wings down", feeding);
		return poses;
	}
}
