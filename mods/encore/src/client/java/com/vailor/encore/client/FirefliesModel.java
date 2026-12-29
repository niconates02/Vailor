package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.firefly.Glow;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Every light circles on a path of its own. Dark ones are only a speck. */
final class FirefliesModel extends EntityModel<FirefliesRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("firefly"), "main");
	private static final float MIDDLE = 15;
	private static final float TOO_DIM = 0.05F;

	private final ModelPart[] insects = new ModelPart[Glow.LIGHTS];
	private final ModelPart[] lights = new ModelPart[Glow.LIGHTS];

	FirefliesModel(ModelPart root) {
		super(root);
		for (int i = 0; i < Glow.LIGHTS; i++) {
			insects[i] = root.getChild("insect" + i);
			lights[i] = insects[i].getChild("light");
		}
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		for (int i = 0; i < Glow.LIGHTS; i++) {
			PartDefinition insect = mesh.getRoot().addOrReplaceChild("insect" + i, CubeListBuilder.create().texOffs(0, 0).addBox(-0.4F, -0.4F, -0.4F, 0.8F, 0.8F, 0.8F),
					PartPose.offset(0, MIDDLE, 0));
			insect.addOrReplaceChild("light", CubeListBuilder.create().texOffs(0, 4).addBox(-0.75F, -0.75F, -0.75F, 1.5F, 1.5F, 1.5F), PartPose.ZERO);
		}
		return LayerDefinition.create(mesh, 16, 16);
	}

	@Override
	public void setupAnim(FirefliesRenderState state) {
		super.setupAnim(state);
		// So that no two swarms move alike.
		float age = state.ageInTicks + state.seed;
		for (int i = 0; i < Glow.LIGHTS; i++) {
			float wide = 5 + i * 5 % 9;
			float pace = 0.018F + i * 3 % 7 * 0.004F;
			float turn = age * pace * (i % 2 == 0 ? 1 : -1) + i * 2.4F;
			insects[i].x = Mth.cos(turn) * wide + Mth.sin(age * 0.11F + i) * 1.5F;
			insects[i].z = Mth.sin(turn * 1.3F + i) * wide;
			insects[i].y = MIDDLE + Mth.sin(age * (0.03F + i % 3 * 0.01F) + i * 1.7F) * 7;
			float glow = state.lit ? Glow.of(i, age) : 0;
			lights[i].visible = glow > TOO_DIM;
			lights[i].xScale = lights[i].yScale = lights[i].zScale = 0.4F + 0.6F * glow;
		}
	}
}
