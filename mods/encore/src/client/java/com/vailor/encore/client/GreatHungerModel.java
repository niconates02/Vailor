package com.vailor.encore.client;

import com.vailor.encore.EncoreMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A box of a head on four stubs of feet. In the ground only its flat top shows; then the upper half with the eyes comes out,
 * and that is the lid of its mouth.
 */
final class GreatHungerModel extends EntityModel<GreatHungerRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("great_hunger"), "main");
	/** How far it sinks in, in sixteenths of a block: up to the line of its mouth. */
	static final float DEPTH = 12;
	/** And how much further while it waits: its top is then a hair above the grass. */
	static final float DEEPER = 6.7F;
	private static final int FEET = 4;

	private final ModelPart lid;
	private final ModelPart[] feet = new ModelPart[FEET];

	GreatHungerModel(ModelPart root) {
		super(root);
		lid = root.getChild("lid");
		for (int i = 0; i < FEET; i++) {
			feet[i] = root.getChild("foot" + i);
		}
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 29).addBox(-11, 0, -11, 22, 7, 22), PartPose.offset(0, 12, 0));
		root.addOrReplaceChild("lid", CubeListBuilder.create().texOffs(0, 0).addBox(-11, -7, -22, 22, 7, 22), PartPose.offset(0, 12, 11));
		for (int i = 0; i < FEET; i++) {
			root.addOrReplaceChild("foot" + i, CubeListBuilder.create().texOffs(88, 0).mirror(i % 2 == 1).addBox(-2.5F, 0, -2.5F, 5, 5, 5),
					PartPose.offset(i % 2 == 0 ? -5 : 5, 19, i < 2 ? -6 : 5));
		}
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(GreatHungerRenderState state) {
		super.setupAnim(state);
		float walk = state.walkAnimationPos * 0.9F;
		float pace = Math.min(1, state.walkAnimationSpeed) * (1 - state.sunk);
		root.y += DEPTH * state.sunk + DEEPER * state.hidden;
		// While it hides it holds its breath: not a crack may show.
		lid.xRot = -0.95F * state.jaw - 0.008F * (1 + Mth.sin(state.ageInTicks * 0.06F)) * (1 - state.hidden);
		root.zRot = Mth.sin(walk) * 0.09F * pace;
		for (int i = 0; i < FEET; i++) {
			feet[i].xRot = Mth.cos(walk + (i == 0 || i == 3 ? 0 : Mth.PI)) * 0.8F * pace;
		}
	}
}
