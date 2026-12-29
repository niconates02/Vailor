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

/** Tiny and plain: a brown lump on six short legs, with two feelers. */
final class TermiteModel extends EntityModel<TermiteRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("termite"), "main");
	static final ModelLayerLocation YOUNG_LAYER = new ModelLayerLocation(EncoreMod.id("termite"), "young");
	private static final int LEGS = 6;

	private final ModelPart head;
	private final ModelPart rightJaw;
	private final ModelPart leftJaw;
	private final ModelPart rightFeeler;
	private final ModelPart leftFeeler;
	private final ModelPart chip;
	private final ModelPart rear;
	private final ModelPart[] legs = new ModelPart[LEGS];

	TermiteModel(ModelPart root) {
		super(root);
		head = root.getChild("head");
		rightJaw = head.getChild("right_jaw");
		leftJaw = head.getChild("left_jaw");
		rightFeeler = head.getChild("right_feeler");
		leftFeeler = head.getChild("left_feeler");
		chip = head.getChild("chip");
		rear = root.getChild("rear");
		for (int i = 0; i < LEGS; i++) {
			legs[i] = root.getChild("leg" + i);
		}
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("rear", CubeListBuilder.create().texOffs(0, 0).addBox(-2, -2, 0, 4, 4, 5), PartPose.offset(0, 21, -0.5F));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(18, 0).addBox(-1.5F, -1.5F, -3, 3, 3, 3), PartPose.offset(0, 21.5F, -0.5F));
		head.addOrReplaceChild("right_jaw", CubeListBuilder.create().texOffs(18, 6).addBox(-0.5F, -0.5F, -1, 1, 1, 1), PartPose.offset(-1, 1, -3));
		head.addOrReplaceChild("left_jaw", CubeListBuilder.create().texOffs(18, 6).addBox(-0.5F, -0.5F, -1, 1, 1, 1), PartPose.offset(1, 1, -3));
		head.addOrReplaceChild("right_feeler", CubeListBuilder.create().texOffs(0, 9).addBox(-0.5F, -0.5F, -3, 1, 1, 3), PartPose.offset(-1, -1.5F, -2.5F));
		head.addOrReplaceChild("left_feeler", CubeListBuilder.create().texOffs(0, 9).addBox(-0.5F, -0.5F, -3, 1, 1, 3), PartPose.offset(1, -1.5F, -2.5F));
		head.addOrReplaceChild("chip", CubeListBuilder.create().texOffs(8, 9).addBox(-2.5F, -0.5F, -1, 5, 1, 1), PartPose.offset(0, 1, -3.5F));
		for (int i = 0; i < LEGS; i++) {
			boolean right = i % 2 == 0;
			root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(20, 9).mirror(!right).addBox(right ? -2 : 0, -0.5F, -0.5F, 2, 1, 1),
					PartPose.offset(right ? -1.5F : 1.5F, 22.3F, -1 + i / 2 * 1.6F));
		}
		return LayerDefinition.create(mesh, 32, 16);
	}

	@Override
	public void setupAnim(TermiteRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6F;
		head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.6F;
		float bite = state.carries ? 0.05F : 0.25F + 0.2F * Mth.sin(age * 0.35F);
		rightJaw.yRot = -bite;
		leftJaw.yRot = bite;
		chip.visible = state.carries;
		rightFeeler.xRot = -0.5F + 0.2F * Mth.sin(age * 0.19F);
		rightFeeler.yRot = 0.45F + 0.15F * Mth.sin(age * 0.13F);
		leftFeeler.xRot = -0.5F + 0.2F * Mth.sin(age * 0.17F + 2);
		leftFeeler.yRot = -0.45F - 0.15F * Mth.sin(age * 0.15F + 1);
		rear.xRot = -0.08F + 0.02F * Mth.sin(age * 0.1F);
		float pace = Math.min(1, state.walkAnimationSpeed * 1.6F);
		for (int i = 0; i < LEGS; i++) {
			boolean right = i % 2 == 0;
			// Three legs on the ground at any time, as insects walk.
			float step = state.walkAnimationPos * 1.6F + ((i / 2 + i % 2) % 2 == 0 ? 0 : Mth.PI);
			float splay = (i / 2 - 1) * 0.5F;
			legs[i].yRot = (right ? 1 : -1) * splay + Mth.cos(step) * 0.5F * pace;
			legs[i].zRot = (right ? -1 : 1) * (0.62F - Math.max(0, Mth.sin(step)) * 0.4F * pace);
		}
	}
}
