package com.vailor.wilds.client.forest;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.pets.PetModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A barrel with a face like a dish, and ear tufts. The head turns nearly all the way round. */
public class OwlModel extends PetModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart tufts;
	private final ModelPart leftFolded;
	private final ModelPart rightFolded;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public OwlModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		tufts = head.getChild("tufts");
		tail = body.getChild("tail");
		leftFolded = body.getChild("left_folded");
		rightFolded = body.getChild("right_folded");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3.5F, 0, -3, 7, 7, 6), PartPose.offsetAndRotation(0, 15.2F, -0.2F, 0.12F, 0, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(26, 0).addBox(-2, 0, -0.5F, 4, 4, 1), PartPose.offsetAndRotation(0, 5, 2.8F, 0.4F, 0, 0));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 13).addBox(-4, -6, -3.5F, 8, 6, 7)
				.texOffs(30, 13).addBox(-1, -3, -4.3F, 2, 2, 1), PartPose.offset(0, 15.7F, -0.3F));
		PartDefinition tufts = head.addOrReplaceChild("tufts", CubeListBuilder.create(), PartPose.ZERO);
		tufts.addOrReplaceChild("left", CubeListBuilder.create()
				.texOffs(36, 13).mirror().addBox(-1, -2, -0.5F, 2, 2, 1), PartPose.offsetAndRotation(3, -5.7F, -2.4F, -0.2F, 0, 0.35F));
		tufts.addOrReplaceChild("right", CubeListBuilder.create()
				.texOffs(36, 13).addBox(-1, -2, -0.5F, 2, 2, 1), PartPose.offsetAndRotation(-3, -5.7F, -2.4F, -0.2F, 0, -0.35F));
		body.addOrReplaceChild("left_folded", CubeListBuilder.create()
				.texOffs(36, 0).addBox(0, 0, -2.5F, 1, 7, 5), PartPose.offsetAndRotation(3.4F, 0.4F, 0.8F, 0.08F, 0, 0));
		body.addOrReplaceChild("right_folded", CubeListBuilder.create().mirror()
				.texOffs(36, 0).addBox(-1, 0, -2.5F, 1, 7, 5), PartPose.offsetAndRotation(-3.4F, 0.4F, 0.8F, 0.08F, 0, 0));
		// Lies along the body here, since the body lies flat in flight.
		body.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(30, 19).addBox(0, 0, -0.5F, 11, 6, 1), PartPose.offset(3.2F, 0.5F, 1.8F));
		body.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(30, 19).addBox(-11, 0, -0.5F, 11, 6, 1), PartPose.offset(-3.2F, 0.5F, 1.8F));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(48, 0).addBox(-1, 0, -1, 2, 1, 2)
				.texOffs(48, 3).addBox(-1, 1, -2, 2, 1, 3);
		root.addOrReplaceChild("left_leg", leg, PartPose.offset(1.7F, 22, -0.5F));
		root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.7F, 22, -0.5F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		// The snowy owl has none to speak of.
		tufts.visible = state.variant != 1;
		look(head, state);
		float spread = spread(state);
		boolean flying = spread > 0.25F;
		leftFolded.visible = rightFolded.visible = !flying;
		leftWing.visible = rightWing.visible = flying;
		body.xRot += 1.25F * spread;
		body.y += 1.5F * spread;
		body.z -= 2 * spread;
		tail.xRot -= 0.35F * spread;
		head.y += 2.5F * spread;
		head.z -= 2.8F * spread;
		// Slow, silent beats.
		float beat = Mth.sin(state.ageInTicks * 0.5F) * 0.65F * spread;
		leftWing.yRot += 0.05F + beat;
		rightWing.yRot -= 0.05F + beat;
		for (ModelPart leg : new ModelPart[] {leftLeg, rightLeg}) {
			leg.xRot += 1.2F * spread;
			leg.y -= 4.3F * spread;
			leg.z += 2.5F * spread;
		}
		float step = Mth.cos(state.walkAnimationPos * 0.9F) * state.walkAnimationSpeed * (1 - spread);
		leftLeg.xRot += step;
		rightLeg.xRot -= step;
		// Now and then looks over its own back, or tips its head to judge a distance.
		// Level while it is turned, and soon back again: most of the time its face shows.
		float away = Math.clamp((Mth.sin(state.ageInTicks * 0.021F + state.phase) - 0.93F) * 15, 0, 1) * (1 - spread);
		head.xRot *= 1 - away;
		head.yRot = Mth.lerp(away, head.yRot, 2.6F);
		head.zRot += Math.clamp(Mth.sin(state.ageInTicks * 0.033F + 2 * state.phase) * 6 - 4.8F, 0, 1) * 0.55F * (1 - spread) * (1 - away);
		head.xRot += 0.5F * state.bite;
		float settled = isOnShoulder(state) ? 0 : state.rest * (1 - spread);
		body.y += 1.2F * settled;
		head.y += 1.9F * settled;
	}
}
