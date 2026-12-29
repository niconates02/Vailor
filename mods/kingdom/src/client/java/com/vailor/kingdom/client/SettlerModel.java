package com.vailor.kingdom.client;

import com.vailor.kingdom.KingdomMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A person of the realm, in two builds. It has every part anyone may need, such as a bun, a skirt or
 * the brim of a hat: each layer's texture paints only some of them and leaves the others clear.
 * {@code art/people.py} reads the boxes below, so keep one part to a line.
 */
final class SettlerModel extends HumanoidModel<SettlerRenderState> {
	static final ModelLayerLocation SLIM = new ModelLayerLocation(KingdomMod.id("settler"), "slim");
	static final ModelLayerLocation BROAD = new ModelLayerLocation(KingdomMod.id("settler"), "broad");
	private static final int WIDTH = 64;
	private static final int HEIGHT = 128;

	SettlerModel(ModelPart root) {
		super(root);
	}

	static LayerDefinition createSlim() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = part(root, "body", 16, 16, -4, 0, -2, 8, 12, 4, 0, 0, 0, 0, false);
		part(body, "coat", 0, 80, -4, 0, -2, 8, 12, 4, 0.3F, 0, 0, 0, false);
		PartDefinition right = part(root, "right_arm", 46, 16, -2, -2, -2, 3, 12, 4, 0, -5, 2, 0, false);
		part(right, "right_sleeve", 30, 80, -2, -2, -2, 3, 12, 4, 0.35F, 0, 0, 0, false);
		PartDefinition left = part(root, "left_arm", 46, 16, -1, -2, -2, 3, 12, 4, 0, 5, 2, 0, true);
		part(left, "left_sleeve", 30, 80, -1, -2, -2, 3, 12, 4, 0.35F, 0, 0, 0, true);
		common(root, body);
		return LayerDefinition.create(mesh, WIDTH, HEIGHT);
	}

	static LayerDefinition createBroad() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = part(root, "body", 16, 16, -5, 0, -2.5F, 10, 12, 5, 0, 0, 0, 0, false);
		part(body, "coat", 0, 80, -5, 0, -2.5F, 10, 12, 5, 0.3F, 0, 0, 0, false);
		PartDefinition right = part(root, "right_arm", 46, 16, -3, -2, -2, 4, 12, 4, 0, -6, 2, 0, false);
		part(right, "right_sleeve", 30, 80, -3, -2, -2, 4, 12, 4, 0.35F, 0, 0, 0, false);
		PartDefinition left = part(root, "left_arm", 46, 16, -1, -2, -2, 4, 12, 4, 0, 6, 2, 0, true);
		part(left, "left_sleeve", 30, 80, -1, -2, -2, 4, 12, 4, 0.35F, 0, 0, 0, true);
		common(root, body);
		return LayerDefinition.create(mesh, WIDTH, HEIGHT);
	}

	private static void common(PartDefinition root, PartDefinition body) {
		PartDefinition head = part(root, "head", 0, 0, -4, -8, -4, 8, 8, 8, 0, 0, 0, 0, false);
		part(head, "hat", 32, 0, -4, -8, -4, 8, 8, 8, 0.4F, 0, 0, 0, false);
		part(head, "nose", 46, 44, -1, -4, -5, 2, 2, 1, -0.15F, 0, 0, 0, false);
		part(head, "beard", 32, 44, -3, -1, -4.6F, 6, 4, 1, 0, 0, 0, 0, false);
		part(head, "long_hair", 32, 34, -4, -1, 2.4F, 8, 8, 2, 0.3F, 0, 0, 0, false);
		part(head, "bun", 52, 34, -2, -8, 4.2F, 4, 4, 2, 0.1F, 0, 0, 0, false);
		part(head, "ponytail", 52, 40, -1.5F, -6, 4.3F, 3, 7, 2, 0, 0, 0, 0, false);
		part(head, "crown", 0, 64, -5, -10, -5, 10, 4, 10, -0.3F, 0, 0, 0, false);
		part(head, "brim", 0, 50, -6.5F, -6.7F, -6.5F, 13, 1, 13, -0.1F, 0, 0, 0, false);
		part(body, "skirt", 0, 34, -5, 10, -3, 10, 8, 6, 0, 0, 0, 0, false);
		part(root, "right_leg", 0, 16, -2, 0, -2, 4, 12, 4, 0, -1.9F, 12, 0, false);
		part(root, "left_leg", 0, 16, -2, 0, -2, 4, 12, 4, 0, 1.9F, 12, 0, true);
	}

	/** One box: where it is painted, where it begins, its size, how much it swells, and what it turns about. */
	private static PartDefinition part(PartDefinition parent, String name, int u, int v, float x, float y, float z, float width, float height,
			float depth, float swell, float atX, float atY, float atZ, boolean mirror) {
		return parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).mirror(mirror)
				.addBox(x, y, z, width, height, depth, new CubeDeformation(swell)), PartPose.offset(atX, atY, atZ));
	}

	@Override
	public void setupAnim(SettlerRenderState state) {
		super.setupAnim(state);
		switch (state.posture) {
			case HURT, DOZING -> {
				rightArm.zRot = 0.15F;
				leftArm.zRot = -0.15F;
				head.yRot = 0.3F;
			}
			case KNEELING -> {
				rightArm.xRot = -0.9F + 0.15F * (float) Math.sin(state.ageInTicks * 0.3F);
				leftArm.xRot = -0.9F - 0.15F * (float) Math.sin(state.ageInTicks * 0.3F);
			}
			case UPRIGHT -> {
			}
		}
	}
}
