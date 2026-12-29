package com.vailor.wilds.client.desert;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A foot, a shell and two pairs of feelers. On a wall all of it turns to follow the wall. */
public class SnailModel extends GestureModel {
	/** Pixels from the middle of the animal to the wall it touches. */
	private static final float TO_WALL = 2.8F;
	private final ModelPart body;
	private final ModelPart foot;
	private final ModelPart head;
	private final ModelPart leftStalk;
	private final ModelPart rightStalk;
	private final ModelPart shell;

	public SnailModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		foot = body.getChild("foot");
		head = body.getChild("head");
		leftStalk = head.getChild("left_stalk");
		rightStalk = head.getChild("right_stalk");
		shell = body.getChild("shell");
	}

	/** Texture positions match art/desert.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0, 24, 0));
		body.addOrReplaceChild("foot", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-1, -1, -3, 2, 1, 7), PartPose.ZERO);
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(18, 0).addBox(-1, -1.5F, -2, 2, 2, 2, new CubeDeformation(-0.05F)), PartPose.offset(0, -0.8F, -2.6F));
		CubeListBuilder stalk = CubeListBuilder.create()
				.texOffs(26, 0).addBox(-0.5F, -3, -0.5F, 1, 3, 1, new CubeDeformation(-0.2F));
		head.addOrReplaceChild("left_stalk", stalk, PartPose.offsetAndRotation(0.6F, -1.2F, -1.3F, 0.3F, 0, 0.35F));
		head.addOrReplaceChild("right_stalk", stalk, PartPose.offsetAndRotation(-0.6F, -1.2F, -1.3F, 0.3F, 0, -0.35F));
		body.addOrReplaceChild("shell", CubeListBuilder.create()
				.texOffs(0, 8).addBox(-1.5F, -4.5F, -1, 3, 5, 3)
				.texOffs(12, 8).addBox(-1.5F, -3.5F, -2, 3, 3, 5, new CubeDeformation(-0.02F))
				.texOffs(28, 8).addBox(-2, -3.5F, -1, 4, 3, 3), PartPose.offsetAndRotation(0, -0.8F, 0.3F, -0.15F, 0, 0));
		return LayerDefinition.create(mesh, 48, 24);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float wall = shown(state).high();
		body.xRot -= Mth.HALF_PI * wall;
		body.y -= 3 * wall;
		body.z -= TO_WALL * wall;
		// Long, short, long, short.
		float creep = Mth.sin(state.ageInTicks * 0.12F) * (1 - state.rest);
		foot.zScale = 1 + 0.08F * creep - 0.45F * state.rest;
		head.z -= 0.3F * creep;
		shell.xRot += 0.04F * creep;
		leftStalk.zRot += Mth.sin(state.ageInTicks * 0.07F) * 0.2F;
		rightStalk.zRot += Mth.sin(state.ageInTicks * 0.09F + 1) * 0.2F;
		// Sealed in.
		head.z += 3 * state.rest;
		head.y -= 0.7F * state.rest;
		leftStalk.yScale = rightStalk.yScale = 1 - 0.95F * state.rest;
		shell.y += 0.5F * state.rest;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		return Map.of("on a wall", DesertRenderState.raised());
	}
}
