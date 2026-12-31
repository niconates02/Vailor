package com.vailor.wilds.client.coast;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The game's salmon grown deep in the chest and thin at the tail, which ends in a crescent. Look 1 has long yellow fins. */
public class TunaModel extends AnimalModel {
	/** Fins are solid, but only half a pixel thick. */
	private static final CubeDeformation THIN = new CubeDeformation(-0.25F, 0, 0);

	private final ModelPart head;
	private final ModelPart back;
	private final ModelPart stalk;
	private final ModelPart leftFin;
	private final ModelPart rightFin;
	private final ModelPart backFin;
	private final ModelPart bellyFin;

	public TunaModel(ModelPart root) {
		super(root);
		head = root.getChild("head");
		back = root.getChild("body_back");
		stalk = back.getChild("stalk");
		leftFin = root.getChild("left_fin");
		rightFin = root.getChild("right_fin");
		backFin = back.getChild("back_fin");
		bellyFin = back.getChild("belly_fin");
	}

	/** Texture positions match art/coast.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body_front", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2, -3.5F, -5, 4, 7, 7), PartPose.offset(0, 19.5F, 0))
				.addOrReplaceChild("top_fin", CubeListBuilder.create()
						.texOffs(0, 14).addBox(-0.5F, -2, 0, 1, 3, 4, THIN), PartPose.offsetAndRotation(0, -3.4F, -3, -0.25F, 0, 0));
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(38, 0).addBox(-1.5F, -2.5F, -4, 3, 5, 4), PartPose.offset(0, 19.5F, -5));
		CubeListBuilder small = CubeListBuilder.create().texOffs(10, 14).addBox(-0.5F, -3, 0, 1, 3, 3, THIN);
		PartDefinition back = root.addOrReplaceChild("body_back", CubeListBuilder.create()
				.texOffs(22, 0).addBox(-1.5F, -2.5F, 0, 3, 5, 5), PartPose.offset(0, 19.5F, 2));
		back.addOrReplaceChild("back_fin", small, PartPose.offsetAndRotation(0, -1.8F, 0.6F, -0.5F, 0, 0));
		back.addOrReplaceChild("belly_fin", small, PartPose.offsetAndRotation(0, 1.8F, 0.6F, 0.5F, 0, Mth.PI));
		PartDefinition stalk = back.addOrReplaceChild("stalk", CubeListBuilder.create()
				.texOffs(52, 0).addBox(-1, -1.5F, 0, 2, 3, 3), PartPose.offset(0, 0, 4.8F));
		stalk.addOrReplaceChild("upper_lobe", CubeListBuilder.create()
				.texOffs(18, 14).addBox(-0.5F, -5, 0, 1, 5, 3, THIN), PartPose.offsetAndRotation(0, 0.6F, 1.6F, -0.6F, 0, 0));
		stalk.addOrReplaceChild("lower_lobe", CubeListBuilder.create()
				.texOffs(18, 14).addBox(-0.5F, -5, 0, 1, 5, 3, new CubeDeformation(-0.23F, 0, 0)), PartPose.offsetAndRotation(0, -0.6F, 1.6F, 0.6F, 0, Mth.PI));
		root.addOrReplaceChild("left_fin", CubeListBuilder.create()
				.texOffs(26, 14).addBox(-1, 0, 0, 1, 2, 5, THIN), PartPose.offsetAndRotation(2.3F, 19.8F, -4, 0.2F, 0.35F, 0));
		root.addOrReplaceChild("right_fin", CubeListBuilder.create().mirror()
				.texOffs(26, 14).addBox(0, 0, 0, 1, 2, 5, THIN), PartPose.offsetAndRotation(-2.3F, 19.8F, -4, 0.2F, -0.35F, 0));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		if (state.variant == 1) {
			backFin.yScale = bellyFin.yScale = 1.5F;
		}
		// Short fast strokes from a stiff body, wider the faster it goes. The rhythm itself must not change, or the tail would jump.
		float beat = Mth.sin(state.ageInTicks * 0.95F + state.phase) * (state.isInWater ? 0.7F + 0.5F * Math.min(1, state.walkAnimationSpeed) : 1.5F);
		head.yRot += 0.05F * beat;
		back.yRot -= 0.16F * beat;
		stalk.yRot -= 0.3F * beat;
		leftFin.yRot += 0.1F * Mth.sin(state.ageInTicks * 0.2F);
		rightFin.yRot -= 0.1F * Mth.sin(state.ageInTicks * 0.2F);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		poses.put("rushing", CoastRenderState.posing(s -> { s.isInWater = true; s.swimming = true; s.walkAnimationSpeed = 1; }));
		return poses;
	}
}
