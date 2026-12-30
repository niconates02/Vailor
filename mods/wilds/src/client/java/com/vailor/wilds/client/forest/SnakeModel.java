package com.vailor.wilds.client.forest;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A broad head, a narrow neck and eight links that swell and taper. The adder coils and lifts its head, the grass snake shows its belly. */
public class SnakeModel extends GestureModel {
	private static final int LINKS = 7;
	private static final float LENGTH = 4;
	private final ModelPart front;
	private final ModelPart head;
	private final ModelPart tongue;
	private final ModelPart[] links = new ModelPart[LINKS];

	public SnakeModel(ModelPart root) {
		super(root);
		front = root.getChild("front");
		head = front.getChild("head");
		tongue = head.getChild("tongue");
		ModelPart link = front;
		for (int i = 0; i < LINKS; i++) {
			links[i] = link.getChild("link" + i);
			link = links[i];
		}
	}

	/** Texture positions match art/forest.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition front = root.addOrReplaceChild("front", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-1.5F, -2, 0, 3, 3, 4), PartPose.offset(0, 23, -12));
		PartDefinition head = front.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 20).addBox(-2.5F, -2.2F, -4, 5, 3, 4)
				.texOffs(18, 20).addBox(-2, -1.4F, -6, 4, 2, 2), PartPose.ZERO);
		head.addOrReplaceChild("tongue", CubeListBuilder.create()
				.texOffs(18, 8).addBox(-1.5F, 0, -3, 3, 0, 3), PartPose.offset(0, -0.2F, -5.6F));
		PartDefinition link = front;
		for (int i = 0; i < LINKS; i++) {
			boolean last = i == LINKS - 1;
			boolean thin = i >= LINKS - 2;
			CubeListBuilder cubes = last ? CubeListBuilder.create().texOffs(26, 0).addBox(-0.5F, 0, 0, 1, 1, 4)
					: thin ? CubeListBuilder.create().texOffs(14, 0).addBox(-1, -1, 0, 2, 2, 4)
					: i < 3 ? CubeListBuilder.create().texOffs(0, 10).addBox(-2, -2, 0, 4, 3, 4)
					: CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -2, 0, 3, 3, 4);
			link = link.addOrReplaceChild("link" + i, cubes, PartPose.offset(0, 0, LENGTH - 0.3F));
		}
		return LayerDefinition.create(mesh, 48, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		float coil = Math.max(shown.threat(), state.rest);
		float dead = shown.high();
		float loose = 1 - Math.max(coil, dead);
		// A wave from head to tail as it goes, a lazy curve when it lies still.
		float phase = state.walkAnimationPos * 1.2F;
		float width = (0.28F + 0.25F * Math.min(1, state.walkAnimationSpeed * 2)) * loose;
		front.yRot += Mth.sin(phase) * width;
		for (int i = 0; i < LINKS; i++) {
			links[i].yRot += Mth.sin(phase - (i + 1) * 1.05F) * width * 1.7F
					+ 1.02F * (i == 0 ? coil - shown.threat() : coil);
		}
		head.yRot -= front.yRot;
		head.yRot += Math.clamp(state.yRot, -50, 50) * Mth.DEG_TO_RAD * (1 - dead);
		front.z += 7 * coil;
		front.x -= 3 * coil;

		// Head up out of the coil, swaying, and forward when it strikes.
		float raised = shown.threat();
		front.xRot -= 0.85F * raised;
		front.y -= 3 * raised;
		links[0].xRot += 0.85F * raised;
		head.xRot += 0.85F * raised;
		front.z -= 5 * state.bite;
		front.yRot += Mth.sin(state.ageInTicks * 0.15F) * 0.12F * raised;
		// Out of the mouth for a moment every few seconds, thin and forked.
		float flick = Math.clamp((Mth.sin(state.ageInTicks * 0.09F + state.phase) - 0.9F) * 25, 0, 1) * (1 - state.rest);
		tongue.visible = dead > 0.5F || flick > 0.1F;
		tongue.xScale = 0.5F;
		tongue.zScale = Math.max(dead, flick);
		tongue.xRot += Mth.sin(state.ageInTicks * 1.7F) * 0.25F * (1 - dead) + 0.5F * dead;

		// Belly up in an untidy heap.
		front.zRot += Mth.PI * dead;
		for (int i = 0; i < LINKS; i++) {
			links[i].yRot += (i % 3 == 1 ? 1.1F : i % 3 == 2 ? -0.9F : 0.3F) * dead;
		}
	}
}
