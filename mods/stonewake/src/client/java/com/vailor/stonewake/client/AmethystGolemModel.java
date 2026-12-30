package com.vailor.stonewake.client;

import com.vailor.stonewake.StonewakeMod;
import net.minecraft.client.model.animal.golem.CopperGolemModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.CopperGolemRenderState;
import net.minecraft.util.Mth;

/** The game's copper golem, with a cluster of crystals growing where that one has its rod: the texture leaves the rod blank. */
final class AmethystGolemModel extends CopperGolemModel {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(StonewakeMod.id("amethyst_golem"), "main");

	private final ModelPart head;
	private final ModelPart body;

	AmethystGolemModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
	}

	static LayerDefinition createLayer() {
		return createBodyLayer().apply(mesh -> {
			PartDefinition body = mesh.getRoot().getChild("body");
			PartDefinition head = body.getChild("head");
			CubeListBuilder cluster = CubeListBuilder.create().texOffs(0, 40).addBox(-4, -7, 0, 8, 7, 0);
			CubeListBuilder bud = CubeListBuilder.create().texOffs(16, 40).addBox(-2.5F, -4, 0, 5, 4, 0);
			cross(head, "cluster", cluster, PartPose.offset(0, -5, 0));
			cross(body, "bud_a", bud, PartPose.offsetAndRotation(-1.8F, -1.2F, 3.2F, -0.35F, 0, -0.15F));
			cross(body, "bud_b", bud, PartPose.offsetAndRotation(2.2F, -0.2F, 3.2F, -0.45F, 0, 0.25F));
			return mesh;
		});
	}

	/** Two leaves of paper crossing, as crystals are in this world. */
	private static void cross(PartDefinition on, String name, CubeListBuilder leaf, PartPose at) {
		PartDefinition middle = on.addOrReplaceChild(name, CubeListBuilder.create(), at);
		middle.addOrReplaceChild("one", leaf, PartPose.rotation(0, Mth.PI / 4, 0));
		middle.addOrReplaceChild("other", leaf, PartPose.rotation(0, -Mth.PI / 4, 0));
	}

	@Override
	public void setupAnim(CopperGolemRenderState state) {
		super.setupAnim(state);
		AmethystGolemRenderState golem = (AmethystGolemRenderState) state;
		head.xRot = Mth.lerp(golem.resting, head.xRot, 0.35F);
		head.yRot *= 1 - golem.resting;
		// It rocks to its own tune.
		float beat = Mth.sin(state.ageInTicks * 0.2F) * golem.humming;
		body.zRot += beat * 0.05F;
		head.zRot += beat * 0.1F;
	}
}
