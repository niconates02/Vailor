package com.vailor.wilds.client.coast;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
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

/** Built like the chicken, with a longer body and long wings in two halves. Calls with its head thrown up. */
public class SeagullModel extends GestureModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart leftFolded;
	private final ModelPart rightFolded;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftTip;
	private final ModelPart rightTip;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public SeagullModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		leftFolded = body.getChild("left_folded");
		rightFolded = body.getChild("right_folded");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftTip = leftWing.getChild("tip");
		rightTip = rightWing.getChild("tip");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/coast.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2.5F, -2.5F, -4.5F, 5, 5, 9), PartPose.offsetAndRotation(0, 18, 0, -0.1F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(28, 0).addBox(-2, -5, -2.5F, 4, 5, 4)
				.texOffs(44, 0).addBox(-1, -3, -5.5F, 2, 1, 3), PartPose.offsetAndRotation(0, -0.8F, -3.5F, 0.1F, 0, 0));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(44, 4).addBox(-1, 0, -3, 2, 1, 3, new CubeDeformation(-0.05F)), PartPose.offset(0, -2, -2.4F));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(44, 8).addBox(-2, -0.5F, 0, 4, 1, 4), PartPose.offsetAndRotation(0, -1.6F, 3.9F, 0.05F, 0, 0));
		body.addOrReplaceChild("left_folded", CubeListBuilder.create()
				.texOffs(0, 14).addBox(0, 0, 0, 1, 4, 10), PartPose.offsetAndRotation(2.4F, -2.7F, -3, 0.06F, 0, 0));
		body.addOrReplaceChild("right_folded", CubeListBuilder.create().mirror()
				.texOffs(0, 14).addBox(-1, 0, 0, 1, 4, 10), PartPose.offsetAndRotation(-2.4F, -2.7F, -3, 0.06F, 0, 0));
		body.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(22, 19).addBox(0, -0.5F, 0, 8, 1, 5), PartPose.offset(2, -1.9F, -3.5F))
				.addOrReplaceChild("tip", CubeListBuilder.create()
						.texOffs(22, 25).addBox(0, -0.5F, 0, 7, 1, 4, new CubeDeformation(-0.02F)), PartPose.offset(7.9F, 0, 0.2F));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(22, 19).addBox(-8, -0.5F, 0, 8, 1, 5), PartPose.offset(-2, -1.9F, -3.5F))
				.addOrReplaceChild("tip", CubeListBuilder.create().mirror()
						.texOffs(22, 25).addBox(-7, -0.5F, 0, 7, 1, 4, new CubeDeformation(-0.02F)), PartPose.offset(-7.9F, 0, 0.2F));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(22, 14).addBox(-0.5F, 0, -0.5F, 1, 3, 1)
				.texOffs(26, 14).addBox(-1, 3, -2.5F, 2, 1, 3);
		root.addOrReplaceChild("left_leg", leg, PartPose.offset(1.4F, 20, 0.5F));
		root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.4F, 20, 0.5F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		float air = shown.airborne();
		boolean spread = air > 0.2F || shown.threat() > 0.2F;
		leftFolded.visible = rightFolded.visible = !spread;
		leftWing.visible = rightWing.visible = spread;
		head.yRot += Math.clamp(state.yRot, -70, 70) * Mth.DEG_TO_RAD * (1 - air);
		head.xRot += state.xRot * Mth.DEG_TO_RAD * (1 - air);
		float step = Mth.cos(state.walkAnimationPos) * state.walkAnimationSpeed * (1 - air);
		leftLeg.xRot += step + 1.45F * air;
		rightLeg.xRot -= step - 1.45F * air;
		// In the air the head sinks between the shoulders and the legs trail behind.
		body.xRot += 0.1F * air;
		head.xRot -= 0.1F * air;
		head.y += 2.2F * air;
		head.z -= 1.6F * air;
		leftLeg.z += 2 * air;
		rightLeg.z += 2 * air;
		// Long slow beats: the shoulder leads, the tip follows.
		float beat = Mth.sin(state.ageInTicks * 0.45F + state.phase) * 0.4F * air;
		float bend = Mth.sin(state.ageInTicks * 0.45F + state.phase - 1.1F) * 0.35F * air;
		leftWing.zRot -= 0.22F * air + beat + 0.8F * shown.threat();
		rightWing.zRot += 0.22F * air + beat + 0.8F * shown.threat();
		leftTip.zRot += 0.25F * air - bend;
		rightTip.zRot -= 0.25F * air - bend;
		leftTip.yRot -= 0.2F;
		rightTip.yRot += 0.2F;
		// Open bill to call or snatch; the call throws the head up.
		float open = Math.max(state.bite, Math.max(shown.threat(), shown.high()));
		jaw.xRot += 0.5F * open;
		head.xRot -= 0.45F * shown.high();
		head.xRot += 1.3F * shown.low();
		body.xRot += 0.35F * shown.low();
		body.y += 3 * state.rest;
		leftLeg.visible = rightLeg.visible = state.rest < 0.8F;
		leftLeg.y += 2.5F * state.rest;
		rightLeg.y += 2.5F * state.rest;
		head.y += 1.5F * state.rest;
	}

	/** The tip of the bill. */
	@Override
	public void toHand(PoseStack pose) {
		body.translateAndRotate(pose);
		head.translateAndRotate(pose);
		pose.translate(0, -0.06F, -0.36F);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		poses.put("flying", CoastRenderState.flying(s -> { }));
		poses.put("bill open", CoastRenderState.posing(s -> s.bite = 1));
		return poses;
	}
}
