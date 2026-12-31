package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** One set of moving parts for every shark, with a separate shape for each kind. */
public class SharkModel extends AnimalModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart tail;
	private final ModelPart tailEnd;
	private final ModelPart leftFin;
	private final ModelPart rightFin;

	public SharkModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		tail = body.getChild("tail");
		tailEnd = tail.getChild("tail_end");
		leftFin = body.getChild("left_fin");
		rightFin = body.getChild("right_fin");
	}

	/** Heavy and torpedo-shaped, with a cone of a snout. Texture positions match art/ocean.py. */
	public static LayerDefinition createGreatWhite() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -6, -7, 10, 11, 14)
				.texOffs(48, 0).addBox(-4.5F, -5.4F, -15, 9, 10, 8), PartPose.offset(0, 14, 0));
		body.addOrReplaceChild("dorsal_fin", CubeListBuilder.create()
				.texOffs(84, 0).addBox(-0.5F, -4, -3, 1, 6, 7)
				.texOffs(102, 0).addBox(-0.5F, -8, -3, 1, 4, 4), PartPose.offsetAndRotation(0, -6, -1, -0.38F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 26).addBox(-4, -4.8F, -6, 8, 6, 6)
				.texOffs(84, 26).addBox(-3.5F, 1.2F, -6, 7, 2, 6, new CubeDeformation(0.06F)), PartPose.offset(0, 0, -15));
		// The brow runs down to the point of the snout.
		head.addOrReplaceChild("snout", CubeListBuilder.create()
				.texOffs(28, 26).addBox(-3, 0, -3, 6, 5, 5)
				.texOffs(52, 26).addBox(-2, 0.5F, -6, 4, 4, 3), PartPose.offsetAndRotation(0, -4.6F, -5.6F, 0.2F, 0, 0));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(0, 40).addBox(-3.5F, 0, -7, 7, 2, 7)
				.texOffs(28, 40).addBox(-3, -1, -6.5F, 6, 1, 6), PartPose.offset(0, 2.4F, 1));
		fins(body, 12, 6, 56, 40, 4.5F, 3, -8);
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 54).addBox(-3.5F, 0, 0, 7, 8, 10), PartPose.offset(0, -5, 7));
		PartDefinition end = tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
				.texOffs(34, 54).addBox(-1.5F, 0, 0, 3, 4, 8), PartPose.offset(0, 1.4F, 10));
		end.addOrReplaceChild("upper_lobe", CubeListBuilder.create()
				.texOffs(56, 50).addBox(-0.5F, -5, -1, 1, 7, 6)
				.texOffs(88, 50).addBox(-0.5F, -12, -1, 1, 7, 4), PartPose.offsetAndRotation(0, 2, 6, -0.55F, 0, 0));
		end.addOrReplaceChild("lower_lobe", CubeListBuilder.create()
				.texOffs(70, 50).addBox(-0.5F, -1, -1, 1, 5, 5)
				.texOffs(100, 50).addBox(-0.5F, 4, -1, 1, 5, 3), PartPose.offsetAndRotation(0, 2.4F, 6, 0.55F, 0, 0));
		return LayerDefinition.create(mesh, 128, 128);
	}

	/** Slender, with a tall sickle of a fin and the head that names it. */
	public static LayerDefinition createHammerhead() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -4.5F, -7, 8, 9, 14)
				.texOffs(44, 0).addBox(-3.5F, -4, -14, 7, 8, 7), PartPose.offset(0, 16, 0));
		body.addOrReplaceChild("dorsal_fin", CubeListBuilder.create()
				.texOffs(94, 0).addBox(-0.5F, -5, -3, 1, 7, 6)
				.texOffs(94, 40).addBox(-0.5F, -12, -3, 1, 7, 4), PartPose.offsetAndRotation(0, -4.5F, -2, -0.45F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 23).addBox(-4, -2, -9, 8, 3, 5), PartPose.offset(0, 0, -14));
		// The forehead slopes down to the hammer.
		head.addOrReplaceChild("brow", CubeListBuilder.create()
				.texOffs(80, 23).addBox(-3, 0, -6, 6, 5, 6), PartPose.offsetAndRotation(0, -3.7F, 0.6F, 0.24F, 0, 0));
		// The two halves of the hammer sweep back, with an eye at each end.
		head.addOrReplaceChild("left_wing", CubeListBuilder.create()
				.texOffs(26, 23).addBox(-1, 0, 0, 7, 2, 4)
				.texOffs(50, 23).addBox(6, -0.2F, 0.4F, 1, 2, 3, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(4, -1.6F, -8.8F, 0, -0.25F, 0));
		head.addOrReplaceChild("right_wing", CubeListBuilder.create().mirror()
				.texOffs(26, 23).addBox(-6, 0, 0, 7, 2, 4)
				.texOffs(50, 23).addBox(-7, -0.2F, 0.4F, 1, 2, 3, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(-4, -1.6F, -8.8F, 0, 0.25F, 0));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(58, 23).addBox(-2.5F, 0, -4, 5, 1, 5, new CubeDeformation(0.05F)), PartPose.offset(0, 1.5F, -1.2F));
		fins(body, 9, 5, 0, 31, 3.5F, 2.5F, -7);
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 37).addBox(-2.5F, 0, 0, 5, 7, 10), PartPose.offset(0, -4, 7));
		tail.addOrReplaceChild("second_fin", CubeListBuilder.create()
				.texOffs(108, 0).addBox(-0.5F, -3, 0, 1, 4, 3), PartPose.offsetAndRotation(0, 0, 5, -0.4F, 0, 0));
		PartDefinition end = tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
				.texOffs(30, 37).addBox(-1, 0, 0, 2, 4, 8), PartPose.offset(0, 1, 10));
		end.addOrReplaceChild("upper_lobe", CubeListBuilder.create()
				.texOffs(50, 37).addBox(-0.5F, -5, -1, 1, 7, 5)
				.texOffs(76, 40).addBox(-0.5F, -13, -1, 1, 8, 3), PartPose.offsetAndRotation(0, 2, 6, -0.85F, 0, 0));
		end.addOrReplaceChild("lower_lobe", CubeListBuilder.create()
				.texOffs(62, 37).addBox(-0.5F, -1, -1, 1, 6, 3), PartPose.offsetAndRotation(0, 2.5F, 6, 0.5F, 0, 0));
		return LayerDefinition.create(mesh, 128, 128);
	}

	private static void fins(PartDefinition body, int length, int depth, int u, int v, float x, float y, float z) {
		body.addOrReplaceChild("left_fin", CubeListBuilder.create()
				.texOffs(u, v).addBox(0, 0, 0, length, 1, depth), PartPose.offsetAndRotation(x, y, z, 0, -0.45F, 0.45F));
		body.addOrReplaceChild("right_fin", CubeListBuilder.create().mirror()
				.texOffs(u, v).addBox(-length, 0, 0, length, 1, depth), PartPose.offsetAndRotation(-x, y, z, 0, 0.45F, -0.45F));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float effort = Math.min(1, state.walkAnimationSpeed);
		float wave = Mth.sin(state.ageInTicks * (0.18F + 0.12F * effort));
		float width = 0.18F + 0.15F * effort;
		body.yRot += wave * width * 0.35F;
		head.yRot -= wave * width * 0.3F;
		sway(state, 0.18F + 0.12F * effort, width, tail, tailEnd);
		leftFin.zRot += Mth.sin(state.ageInTicks * 0.06F) * 0.06F;
		rightFin.zRot -= Mth.sin(state.ageInTicks * 0.06F) * 0.06F;
		jaw.xRot += 0.08F + 0.9F * state.bite;
		head.xRot -= 0.35F * state.bite;
	}
}
