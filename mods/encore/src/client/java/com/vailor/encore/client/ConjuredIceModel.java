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

/** A rough lump: one block with two slabs grown out of it and icicles below. Its shadow is a model of its own. */
final class ConjuredIceModel extends EntityModel<ConjuredIceRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("conjured_ice"), "main");
	static final ModelLayerLocation SHADOW_LAYER = new ModelLayerLocation(EncoreMod.id("conjured_ice"), "shadow");

	ConjuredIceModel(ModelPart root) {
		super(root);
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("block", CubeListBuilder.create().texOffs(0, 0).addBox(-10, -21, -10, 20, 18, 20)
				.texOffs(0, 38).addBox(-12, -17, -7, 24, 10, 14)
				.texOffs(0, 62).addBox(-7, -24, -8, 14, 4, 16)
				.texOffs(60, 62).addBox(-7, -16, -12, 12, 11, 24), PartPose.offset(0, 24, 0));
		root.addOrReplaceChild("icicles", CubeListBuilder.create().texOffs(80, 0).addBox(-6, -3, -5, 3, 3, 3)
				.texOffs(80, 0).addBox(3, -3, 2, 3, 3, 3).texOffs(80, 6).addBox(1, -3, -6, 2, 2, 2), PartPose.offset(0, 24, 0));
		return LayerDefinition.create(mesh, 144, 98);
	}

	static LayerDefinition createShadowLayer() {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("shadow", CubeListBuilder.create().texOffs(0, 0).addBox(-16, 0, -16, 32, 0, 32), PartPose.offset(0, 24, 0));
		return LayerDefinition.create(mesh, 128, 32);
	}

	@Override
	public void setupAnim(ConjuredIceRenderState state) {
		super.setupAnim(state);
		if (state.shakes) {
			root.zRot = Mth.sin(state.ageInTicks * 2.3F) * 0.03F;
			root.xRot = Mth.cos(state.ageInTicks * 1.9F) * 0.03F;
		} else {
			root.yRot = Mth.sin(state.ageInTicks * 0.05F) * 0.12F;
		}
	}
}
