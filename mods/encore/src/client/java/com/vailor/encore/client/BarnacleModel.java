package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Four long jaws around a mouth, like the petals of a flower, and a tuft of tentacles behind. It looks along -z and turns about
 * its middle. Its tongue is a model of its own, one block long, to be stretched.
 */
final class BarnacleModel extends EntityModel<BarnacleRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("barnacle"), "main");
	static final ModelLayerLocation TONGUE_LAYER = new ModelLayerLocation(EncoreMod.id("barnacle"), "tongue");
	static final ModelLayerLocation TIP_LAYER = new ModelLayerLocation(EncoreMod.id("barnacle"), "tip");
	/** The middle of its body, as high above the ground as its mouth is: see Barnacle. */
	static final float MIDDLE = 24 - 12.3F;
	private static final int JAWS = 4;
	private static final int TENTACLES = 8;
	private static final float IDLE = 0.62F;
	private static final float OPEN = 1.2F;

	private final ModelPart body;
	private final ModelPart[] jaws = new ModelPart[JAWS];
	private final ModelPart[] ends = new ModelPart[JAWS];
	private final ModelPart[] tentacles = new ModelPart[TENTACLES];

	BarnacleModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		for (int i = 0; i < JAWS; i++) {
			jaws[i] = body.getChild("side" + i).getChild("jaw");
			ends[i] = jaws[i].getChild("end");
		}
		for (int i = 0; i < TENTACLES; i++) {
			tentacles[i] = body.getChild("tentacle" + i);
		}
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -5, -4, 10, 10, 9)
				.texOffs(38, 0).addBox(-3.5F, -3.5F, 5, 7, 7, 3), PartPose.offset(0, MIDDLE, 0));
		for (int i = 0; i < JAWS; i++) {
			PartDefinition side = body.addOrReplaceChild("side" + i, CubeListBuilder.create(),
					PartPose.offsetAndRotation(0, 0, -3, 0, 0, (i + 0.5F) * Mth.HALF_PI));
			// Its inner side looks down here, with a row of teeth along each edge.
			PartDefinition jaw = side.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 19).addBox(-4, -4, -16, 8, 4, 17)
					.texOffs(0, 40).addBox(-3.9F, 0, -16, 0, 3, 15)
					.texOffs(0, 40).addBox(3.9F, 0, -16, 0, 3, 15), PartPose.offset(0, -3.5F, 0));
			jaw.addOrReplaceChild("end", CubeListBuilder.create().texOffs(50, 19).addBox(-4, -4, -8, 8, 4, 8)
					.texOffs(30, 40).addBox(-4, 0, -7.9F, 8, 3, 0)
					.texOffs(30, 43).addBox(-3.9F, 0, -8, 0, 3, 8)
					.texOffs(30, 43).addBox(3.9F, 0, -8, 0, 3, 8), PartPose.offset(0, 0, -16));
		}
		for (int i = 0; i < TENTACLES; i++) {
			float turn = i * Mth.TWO_PI / TENTACLES;
			PartDefinition tentacle = body.addOrReplaceChild("tentacle" + i, CubeListBuilder.create().texOffs(58, 0).addBox(-0.5F, -0.5F, 0, 1, 1, 8 + i % 3),
					PartPose.offset(Mth.cos(turn) * 2.8F, Mth.sin(turn) * 2.8F, 7));
			tentacle.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(58, 0).addBox(-0.5F, -0.5F, 0, 1, 1, 7), PartPose.offset(0, 0, 8 + i % 3));
		}
		return LayerDefinition.create(mesh, 96, 64);
	}

	/** Runs from its start along the z axis for one block. */
	static LayerDefinition createTongueLayer() {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("tongue", CubeListBuilder.create().texOffs(0, 0).addBox(-1, -1, 0, 2, 2, 16), PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 32);
	}

	static LayerDefinition createTipLayer() {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 19).addBox(-1.5F, -1.5F, -2, 3, 3, 5), PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(BarnacleRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float pace = Math.min(1, state.walkAnimationSpeed * 2);
		body.xRot = state.xRot * Mth.DEG_TO_RAD;
		body.yRot = state.yRot * Mth.DEG_TO_RAD;
		body.zRot = Mth.sin(age * 0.03F) * 0.12F;
		// It swims as a jellyfish does: jaws slowly apart, quickly together.
		float beat = Mth.sin(age * 0.16F + 0.5F * Mth.sin(age * 0.16F));
		for (int i = 0; i < JAWS; i++) {
			float idle = IDLE + (0.07F + 0.13F * pace) * (1 + beat) - 0.15F * pace;
			jaws[i].xRot = -Mth.lerp(state.jaw, idle, OPEN + 0.05F * Mth.sin(age * 0.9F + i * 1.7F));
			ends[i].xRot = Mth.lerp(state.jaw, 0.3F, 0.5F);
		}
		for (int i = 0; i < TENTACLES; i++) {
			float turn = i * Mth.TWO_PI / TENTACLES;
			float wave = Mth.sin(age * 0.13F + i * 1.3F);
			float spread = 0.3F + 0.1F * beat;
			tentacles[i].xRot = -Mth.sin(turn) * spread + wave * 0.15F;
			tentacles[i].yRot = Mth.cos(turn) * spread + wave * 0.1F;
			tentacles[i].getChild("tail").xRot = Mth.sin(age * 0.13F + i * 1.3F - 1) * 0.4F;
			tentacles[i].getChild("tail").yRot = -Mth.cos(turn) * spread * 0.6F;
		}
	}
}
