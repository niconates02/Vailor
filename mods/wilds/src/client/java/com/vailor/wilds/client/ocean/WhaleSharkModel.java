package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The largest fish: a broad flat head, a mouth as wide as the head, and a slow tail. */
public class WhaleSharkModel extends AnimalModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart tail;
	private final ModelPart tailEnd;
	private final ModelPart leftFin;
	private final ModelPart rightFin;

	public WhaleSharkModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		tail = body.getChild("tail");
		tailEnd = tail.getChild("tail_end");
		leftFin = body.getChild("left_fin");
		rightFin = body.getChild("right_fin");
	}

	/** Texture positions match art/open_sea.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-13, -9, -24, 26, 18, 26)
				.texOffs(104, 0).addBox(-11, -8, 2, 22, 15, 22), PartPose.offset(0, 10, 0));
		body.addOrReplaceChild("dorsal_fin", CubeListBuilder.create()
				.texOffs(62, 72).addBox(-1, -10, 0, 2, 12, 10), PartPose.offsetAndRotation(0, -8, 8, -0.5F, 0, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 44).addBox(-12, -7, -18, 24, 8, 19), PartPose.offset(0, 0.5F, -24));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(86, 44).addBox(-11.5F, 0, -17, 23, 4, 18), PartPose.offset(0, 1, 0));
		for (int side = -1; side <= 1; side += 2) {
			boolean left = side > 0;
			body.addOrReplaceChild(left ? "left_fin" : "right_fin", CubeListBuilder.create().mirror(!left)
					.texOffs(0, 72).addBox(left ? 0 : -20, -1, 0, 20, 2, 10), PartPose.offsetAndRotation(side * 12, 6, -17, 0, side * -0.5F, side * 0.35F));
		}
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(168, 44).addBox(-7, -6, -2, 14, 11, 24), PartPose.offset(0, -1, 24));
		PartDefinition end = tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
				.texOffs(192, 0).addBox(-3.5F, -4, -2, 7, 7, 14), PartPose.offset(0, -1, 22));
		end.addOrReplaceChild("upper_lobe", CubeListBuilder.create()
				.texOffs(88, 72).addBox(-1, -20, -2, 2, 22, 9), PartPose.offsetAndRotation(0, -1, 9, -0.6F, 0, 0));
		end.addOrReplaceChild("lower_lobe", CubeListBuilder.create()
				.texOffs(112, 72).addBox(-1, -1, -2, 2, 12, 7), PartPose.offsetAndRotation(0, 0, 9, 0.5F, 0, 0));
		return LayerDefinition.create(mesh, 256, 128);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float effort = Math.min(1, state.walkAnimationSpeed);
		float speed = 0.07F + 0.05F * effort;
		float width = 0.12F + 0.12F * effort;
		float wave = Mth.sin(state.ageInTicks * speed + 0.9F);
		body.yRot += wave * width * 0.3F;
		head.yRot -= wave * width * 0.3F;
		sway(state, speed, width, tail, tailEnd);
		float balance = Mth.sin(state.ageInTicks * 0.05F + state.phase) * 0.06F;
		leftFin.zRot += balance;
		rightFin.zRot -= balance;
		float open = Math.max(state.bite, OpenSeaRenderState.of(state).feeding);
		jaw.xRot += 0.4F * open;
		head.xRot -= 0.12F * open;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		OpenSeaRenderState feeding = new OpenSeaRenderState();
		feeding.feeding = 1;
		feeding.walkAnimationSpeed = 0.5F;
		poses.put("feeding", feeding);
		return poses;
	}
}
