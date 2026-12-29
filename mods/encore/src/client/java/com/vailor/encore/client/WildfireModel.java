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

/** A burning column with a dark helmet, all but hidden under four great slabs that hang from its shoulders like a tent. */
final class WildfireModel extends EntityModel<WildfireRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(EncoreMod.id("wildfire"), "main");
	private static final int SHIELDS = 4;
	/** Where they hang: two in front, two behind, so that the last two still guard its face. */
	private static final float[] SIDES = {-0.8F, 0.8F, -2.35F, 2.35F};
	private static final float[] SIDES_OPENED = {-1.45F, 1.45F, -2.5F, 2.5F};
	private static final float SLOPE = 0.55F;

	private final ModelPart head;
	private final ModelPart body;
	private final ModelPart tail;
	private final ModelPart[] shoulders = new ModelPart[SHIELDS];
	private final ModelPart[] shields = new ModelPart[SHIELDS];

	WildfireModel(ModelPart root) {
		super(root);
		head = root.getChild("head");
		body = root.getChild("body");
		tail = body.getChild("tail");
		for (int i = 0; i < SHIELDS; i++) {
			shoulders[i] = root.getChild("shoulder" + i);
			shields[i] = shoulders[i].getChild("shield");
		}
	}

	static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8)
				.texOffs(32, 0).addBox(-4.5F, -11.5F, -4.5F, 9, 12, 9), PartPose.offset(0, -4.5F, 0));
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(32, 22).addBox(-3, 0, -3, 6, 13, 6), PartPose.offset(0, -5, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(56, 22).addBox(-2.5F, 0, -2.5F, 5, 14, 5), PartPose.offset(0, 13, 0));
		for (int i = 0; i < SHIELDS; i++) {
			PartDefinition shoulder = root.addOrReplaceChild("shoulder" + i, CubeListBuilder.create(), PartPose.offset(0, -4.5F, 0));
			shoulder.addOrReplaceChild("shield", CubeListBuilder.create().texOffs(0, 22).addBox(-6, 0, -4, 12, 27, 4), PartPose.offset(0, 0, -3.5F));
		}
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(WildfireRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float bob = Mth.sin(age * 0.08F);
		float slumped = state.slumped;
		float raised = state.raised;
		float opened = state.opened;
		float pace = Math.min(1, state.walkAnimationSpeed);

		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.xRot = state.xRot * Mth.DEG_TO_RAD + 0.7F * slumped - 0.25F * raised;
		head.y += bob + 4 * slumped;
		body.y += bob + 2 * slumped;
		body.xRot = 0.12F * slumped + 0.15F * pace;
		tail.xRot = Mth.sin(age * 0.11F) * 0.08F + 0.2F * pace;
		tail.zRot = Mth.cos(age * 0.09F) * 0.06F;

		for (int i = 0; i < SHIELDS; i++) {
			shoulders[i].visible = i < state.shields;
			shoulders[i].yRot = Mth.lerp(opened, SIDES[i], SIDES_OPENED[i]);
			shoulders[i].y += bob - 5 * raised;
			// They breathe, and before the slam they spread like wings.
			shields[i].xRot = -SLOPE - 0.05F * Mth.sin(age * 0.1F + i * 1.7F) - 0.85F * raised - 0.2F * opened;
		}
	}
}
