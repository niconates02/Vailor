package com.vailor.wilds.client.coast;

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

/** A heavy bird behind a long bill. The pouch under it swells, and it falls on fish with its wings folded back. */
public class PelicanModel extends GestureModel {
	private final ModelPart whole;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart pouch;
	private final ModelPart leftFolded;
	private final ModelPart rightFolded;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftTip;
	private final ModelPart rightTip;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public PelicanModel(ModelPart root) {
		super(root);
		whole = root.getChild("whole");
		ModelPart body = whole.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		pouch = head.getChild("pouch");
		leftFolded = body.getChild("left_folded");
		rightFolded = body.getChild("right_folded");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftTip = leftWing.getChild("tip");
		rightTip = rightWing.getChild("tip");
		leftLeg = whole.getChild("left_leg");
		rightLeg = whole.getChild("right_leg");
	}

	/** Texture positions match art/coast.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition whole = mesh.getRoot().addOrReplaceChild("whole", CubeListBuilder.create(), PartPose.offset(0, 16.5F, 0));
		PartDefinition body = whole.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3.5F, -3.5F, -5.5F, 7, 7, 11), PartPose.rotation(-0.12F, 0, 0));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(36, 0).addBox(-1.5F, -7, -1.5F, 3, 8, 3), PartPose.offsetAndRotation(0, -2.5F, -4.2F, 0.05F, 0, 0));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(48, 0).addBox(-2, -4, -3, 4, 4, 5)
				.texOffs(66, 0).addBox(-1.5F, -2, -13, 3, 1, 10), PartPose.offsetAndRotation(0, -6, 0, 0.3F, 0, 0));
		head.addOrReplaceChild("pouch", CubeListBuilder.create()
				.texOffs(92, 0).addBox(-1.5F, 0, -9, 3, 3, 9, new CubeDeformation(-0.06F)), PartPose.offset(0, -1.1F, -2.9F));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(48, 12).addBox(-2.5F, -0.5F, 0, 5, 1, 4), PartPose.offsetAndRotation(0, -2.2F, 4.9F, 0, 0, 0));
		body.addOrReplaceChild("left_folded", CubeListBuilder.create()
				.texOffs(0, 18).addBox(0, 0, 0, 1, 5, 12), PartPose.offsetAndRotation(3.4F, -3.7F, -4, 0.04F, 0, 0));
		body.addOrReplaceChild("right_folded", CubeListBuilder.create().mirror()
				.texOffs(0, 18).addBox(-1, 0, 0, 1, 5, 12), PartPose.offsetAndRotation(-3.4F, -3.7F, -4, 0.04F, 0, 0));
		body.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(26, 18).addBox(0, -0.5F, 0, 12, 1, 7), PartPose.offset(3, -2.9F, -4.5F))
				.addOrReplaceChild("tip", CubeListBuilder.create()
						.texOffs(26, 26).addBox(0, -0.5F, 0, 10, 1, 6, new CubeDeformation(-0.02F)), PartPose.offset(11.9F, 0, 0.2F));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(26, 18).addBox(-12, -0.5F, 0, 12, 1, 7), PartPose.offset(-3, -2.9F, -4.5F))
				.addOrReplaceChild("tip", CubeListBuilder.create().mirror()
						.texOffs(26, 26).addBox(-10, -0.5F, 0, 10, 1, 6, new CubeDeformation(-0.02F)), PartPose.offset(-11.9F, 0, 0.2F));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(64, 18).addBox(-1, 0.5F, -1, 2, 3, 2)
				.texOffs(74, 18).addBox(-1.5F, 3.5F, -3, 3, 1, 4);
		whole.addOrReplaceChild("left_leg", leg, PartPose.offset(2, 3, 1));
		whole.addOrReplaceChild("right_leg", leg, PartPose.offset(-2, 3, 1));
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		CoastRenderState coast = state instanceof CoastRenderState own ? own : null;
		float dive = coast == null ? 0 : coast.dive;
		float full = coast == null ? 0 : coast.pouch;
		float air = Math.max(shown.airborne(), dive);
		float level = air * (1 - dive);
		boolean spread = air > 0.2F || shown.threat() > 0.2F;
		leftFolded.visible = rightFolded.visible = !spread;
		leftWing.visible = rightWing.visible = spread;
		neck.yRot += Math.clamp(state.yRot, -70, 70) * Mth.DEG_TO_RAD * (1 - air);
		head.xRot += state.xRot * Mth.DEG_TO_RAD * (1 - air);
		float step = Mth.cos(state.walkAnimationPos * 0.8F) * state.walkAnimationSpeed * (1 - air);
		leftLeg.xRot += step + 1.45F * air;
		rightLeg.xRot -= step - 1.45F * air;
		leftLeg.z += 2 * air;
		rightLeg.z += 2 * air;
		whole.zRot += step * 0.1F;
		// Flying: neck drawn in, so that the head rests on the shoulders.
		neck.y += 4 * level;
		neck.z += 0.5F * level;
		head.xRot -= 0.2F * level;
		// Diving: one straight line from the tip of the bill to the tail.
		whole.xRot += 1.15F * dive;
		neck.xRot += 1.6F * dive;
		neck.y += 2 * dive;
		head.xRot -= 1.85F * dive;
		float beat = Mth.sin(state.ageInTicks * 0.3F + state.phase) * 0.35F * level;
		float bend = Mth.sin(state.ageInTicks * 0.3F + state.phase - 1.1F) * 0.3F * level;
		leftWing.zRot -= 0.15F * level + beat + 0.6F * shown.threat() + 0.3F * dive;
		rightWing.zRot += 0.15F * level + beat + 0.6F * shown.threat() + 0.3F * dive;
		leftTip.zRot += 0.2F * level - bend;
		rightTip.zRot -= 0.2F * level - bend;
		leftWing.yRot -= 0.75F * dive;
		rightWing.yRot += 0.75F * dive;
		leftTip.yRot -= 0.12F + 0.55F * dive;
		rightTip.yRot += 0.12F + 0.55F * dive;
		// The pouch: a thin fold when empty, a bag when full. The bill opens by dropping it.
		pouch.yScale = Mth.lerp(full, 0.6F, 1.6F);
		pouch.xScale = 1 + 0.35F * full;
		pouch.xRot += 0.4F * Math.max(state.bite, shown.threat());
		neck.xRot += 1.1F * shown.low();
		head.xRot -= 0.5F * shown.low() + 0.4F * shown.high();
		whole.y += 3.8F * state.rest;
		leftLeg.visible = rightLeg.visible = state.rest < 0.8F;
		leftLeg.y -= 3.8F * state.rest;
		rightLeg.y -= 3.8F * state.rest;
		neck.y += 3 * state.rest;
		head.xRot += 0.2F * state.rest;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		poses.put("flying", CoastRenderState.flying(s -> { }));
		poses.put("pouch full", CoastRenderState.posing(s -> s.pouch = 1));
		poses.put("diving", CoastRenderState.flying(s -> s.dive = 1));
		return poses;
	}
}
