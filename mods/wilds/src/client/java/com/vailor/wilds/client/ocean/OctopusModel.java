package com.vailor.wilds.client.ocean;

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

/** A soft round head on eight arms that bend once. It crawls on them, trails them when it shoots off, and can lie flat. */
public class OctopusModel extends AnimalModel {
	private static final int ARMS = 8;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart[] arms = new ModelPart[ARMS];
	private final ModelPart[] ends = new ModelPart[ARMS];

	public OctopusModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		for (int i = 0; i < ARMS; i++) {
			arms[i] = body.getChild("arm" + i);
			ends[i] = arms[i].getChild("end");
		}
	}

	/** Texture positions match art/open_sea.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 18).addBox(-3.5F, -2, -3.5F, 7, 4, 7), PartPose.offset(0, 19, 0));
		body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4.5F, -8, -4.5F, 9, 9, 9), PartPose.offsetAndRotation(0, -1, 0, -0.22F, 0, 0));
		for (int i = 0; i < ARMS; i++) {
			float angle = (i + 0.5F) * Mth.TWO_PI / ARMS;
			PartDefinition arm = body.addOrReplaceChild("arm" + i, CubeListBuilder.create()
					.texOffs(28, 18).addBox(-1, -1, -1, 2, 2, 7), PartPose.offsetAndRotation(Mth.sin(angle) * 3, 0.8F, Mth.cos(angle) * 3, -0.42F, angle, 0));
			arm.addOrReplaceChild("end", CubeListBuilder.create()
					.texOffs(46, 18).addBox(-1, -1, -1, 2, 2, 7, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(0, 0, 5.8F, 0.5F, 0, 0));
		}
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		OpenSeaRenderState sea = OpenSeaRenderState.of(state);
		float hiding = sea.hiding;
		float jetting = sea.jetting;
		float still = 1 - Math.max(hiding, jetting);
		float breath = Mth.sin(state.ageInTicks * 0.08F + state.phase);
		float effort = Math.min(1, state.walkAnimationSpeed);
		for (int i = 0; i < ARMS; i++) {
			// Neighbouring arms take turns.
			float step = Mth.sin(state.walkAnimationPos * 0.7F + i * 2.4F) * effort * still;
			float idle = Mth.sin(state.ageInTicks * 0.07F + state.phase + i * 1.9F) * still;
			float trail = Mth.sin(state.ageInTicks * 0.35F + i * 0.4F) * jetting;
			arms[i].xRot += step * 0.22F + idle * 0.03F + 0.3F * hiding - 1.1F * jetting + trail * 0.08F;
			arms[i].yRot += step * 0.2F;
			ends[i].xRot += -step * 0.25F + idle * 0.12F - 0.38F * hiding - 0.6F * jetting + trail * 0.14F;
			ends[i].yRot += idle * 0.15F;
		}
		head.xScale *= 1 + breath * 0.015F * still + 0.12F * hiding - 0.06F * jetting;
		head.zScale *= 1 + breath * 0.015F * still + 0.12F * hiding - 0.06F * jetting;
		head.yScale *= 1 - 0.45F * hiding + 0.14F * jetting;
		head.xRot += 0.2F * Math.max(hiding, jetting);
		body.y += 2.6F * hiding - 3 * jetting;
		// The head leads the way.
		body.xRot += 1.35F * jetting;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		OpenSeaRenderState hiding = new OpenSeaRenderState();
		hiding.hiding = 1;
		poses.put("hiding", hiding);
		OpenSeaRenderState jetting = new OpenSeaRenderState();
		jetting.jetting = 1;
		poses.put("shooting off", jetting);
		return poses;
	}
}
