package com.vailor.wilds.client.desert;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** One round body for every beetle. Horns and jaws are there for those whose texture paints them. */
public class BeetleModel extends GestureModel {
	private static final int PAIRS = 3;
	private static final float HIDDEN = 0.01F;
	private final ModelPart body;
	private final ModelPart leftCover;
	private final ModelPart rightCover;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart[] leftLegs = new ModelPart[PAIRS];
	private final ModelPart[] rightLegs = new ModelPart[PAIRS];

	public BeetleModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		leftCover = body.getChild("left_cover");
		rightCover = body.getChild("right_cover");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		for (int i = 0; i < PAIRS; i++) {
			leftLegs[i] = body.getChild("left_leg_" + i);
			rightLegs[i] = body.getChild("right_leg_" + i);
		}
	}

	/** Texture positions match art/desert.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-1.5F, -0.5F, -1.5F, 3, 1, 4)
				.texOffs(14, 0).addBox(-1.5F, -1.2F, -3.3F, 3, 2, 2), PartPose.offset(0, 22.7F, 0));
		body.addOrReplaceChild("horn", CubeListBuilder.create()
				.texOffs(0, 6).addBox(-0.5F, -2.5F, -1, 1, 3, 1), PartPose.offsetAndRotation(0, -0.5F, -3, 0.5F, 0, 0));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left" : "right";
			body.addOrReplaceChild(name + "_jaw", CubeListBuilder.create().mirror(side < 0)
							.texOffs(4, 6).addBox(-0.5F, -0.5F, -3, 1, 1, 3),
					PartPose.offsetAndRotation(side * 0.9F, 0.2F, -3.2F, 0, side * -0.25F, 0));
			body.addOrReplaceChild(name + "_cover", CubeListBuilder.create().mirror(side < 0)
					.texOffs(24, 0).addBox(side > 0 ? 0 : -2, -0.5F, 0, 2, 2, 4), PartPose.offset(0, -1.3F, -1.4F));
			body.addOrReplaceChild(name + "_wing", CubeListBuilder.create().mirror(side < 0)
					.texOffs(12, 6).addBox(side > 0 ? 0 : -6, 0, -0.5F, 6, 0, 3), PartPose.offset(side * 0.8F, -0.9F, -0.8F));
			for (int i = 0; i < PAIRS; i++) {
				body.addOrReplaceChild(name + "_leg_" + i, CubeListBuilder.create().mirror(side < 0)
								.texOffs(32, 7).addBox(side > 0 ? 0 : -2, 0, -0.5F, 2, 1, 1),
						PartPose.offsetAndRotation(side * 1.2F, 0, -1 + 1.5F * i, 0, side * (0.45F - 0.45F * i), side * 0.35F));
			}
		}
		return LayerDefinition.create(mesh, 48, 16);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		Gestures.Shown shown = shown(state);
		float back = shown.low();
		float air = shown.airborne() * (1 - back);
		float speed = Math.min(1, state.walkAnimationSpeed * 3) * (1 - air);
		for (int i = 0; i < PAIRS; i++) {
			float walk = Mth.cos(state.walkAnimationPos * 3 + i * Mth.PI) * 0.5F * speed;
			// Six legs looking for ground that is not there.
			float kick = Mth.sin(state.ageInTicks * 0.8F + i * 2.1F) * 0.6F * back;
			leftLegs[i].yRot += walk + kick;
			rightLegs[i].yRot += walk + kick;
			leftLegs[i].zRot -= 0.5F * back - 0.4F * air;
			rightLegs[i].zRot += 0.5F * back - 0.4F * air;
		}
		body.zRot += Mth.PI * back;
		body.y -= 0.4F * back;
		body.zRot += Mth.sin(state.ageInTicks * 0.5F) * 0.12F * back;

		body.xRot -= 0.35F * air;
		leftCover.yRot += 0.6F * air;
		rightCover.yRot -= 0.6F * air;
		leftCover.zRot -= 0.8F * air;
		rightCover.zRot += 0.8F * air;
		leftWing.xScale = rightWing.xScale = Math.max(HIDDEN, air);
		float beat = Mth.sin(state.ageInTicks * 2.4F) * 0.7F * air;
		leftWing.zRot -= 0.2F * air + beat;
		rightWing.zRot += 0.2F * air + beat;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		return Map.of("flying", DesertRenderState.flying(), "on its back", DesertRenderState.lowered());
	}
}
