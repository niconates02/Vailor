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
import org.jspecify.annotations.Nullable;

/**
 * The two great squids of the deep, built upright like the small one: mantle above, arms below. It tilts to swim,
 * the tip of its mantle first. Drawn at twice the usual size, as the whales are.
 */
public class DeepSquidModel extends AnimalModel {
	private static final float SCALE = 2;
	private static final int ARMS = 8;
	private final ModelPart body;
	private final ModelPart mantle;
	/** Of the colossal squid. The giant has a single one. */
	private final @Nullable ModelPart leftFin;
	private final @Nullable ModelPart rightFin;
	private final @Nullable ModelPart fin;
	private final ModelPart[] arms = new ModelPart[ARMS];
	private final ModelPart[] ends = new ModelPart[ARMS];
	private final ModelPart[] tentacles = new ModelPart[2];
	private final ModelPart[] tentacleEnds = new ModelPart[2];

	public DeepSquidModel(ModelPart root) {
		super(root);
		body = root.getChild("whole").getChild("body");
		mantle = body.getChild("mantle");
		leftFin = mantle.hasChild("left_fin") ? mantle.getChild("left_fin") : null;
		rightFin = mantle.hasChild("right_fin") ? mantle.getChild("right_fin") : null;
		fin = mantle.hasChild("fin") ? mantle.getChild("fin") : null;
		ModelPart head = body.getChild("head");
		for (int i = 0; i < ARMS; i++) {
			arms[i] = head.getChild("arm" + i);
			ends[i] = arms[i].getChild("end");
		}
		for (int i = 0; i < 2; i++) {
			tentacles[i] = head.getChild("tentacle" + i);
			tentacleEnds[i] = tentacles[i].getChild("end");
		}
	}

	/** Slender, with a fin like the head of an arrow and a flat club on each long tentacle. Texture positions match art/open_sea.py. */
	public static LayerDefinition createGiant() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = body(mesh, 16);
		PartDefinition mantle = body.addOrReplaceChild("mantle", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -19, -4, 8, 19, 8)
				.texOffs(32, 0).addBox(-3, -22, -3, 6, 3, 6), PartPose.offset(0, 5, 0));
		// One square slab standing on its corner makes the arrowhead.
		mantle.addOrReplaceChild("fin", CubeListBuilder.create()
				.texOffs(0, 32).addBox(-8, -8, -1, 16, 16, 2), PartPose.offsetAndRotation(0, -13, 0, 0, 0, Mth.PI / 4));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(64, 0).addBox(-3.5F, -0.5F, -3.5F, 7, 7, 7, new CubeDeformation(-0.05F))
				.texOffs(96, 0).addBox(3.2F, 0.6F, -3, 1, 5, 5)
				.texOffs(96, 0).mirror().addBox(-4.2F, 0.6F, -3, 1, 5, 5)
				.mirror(false).texOffs(84, 32).addBox(-1.5F, -1, -5, 3, 4, 2), PartPose.offset(0, 5, 0));
		for (int i = 0; i < ARMS; i++) {
			PartDefinition arm = head.addOrReplaceChild("arm" + i, CubeListBuilder.create()
					.texOffs(38, 32).addBox(-1, 0, -1, 2, 9, 2), around(i, 2.4F, 6));
			arm.addOrReplaceChild("end", CubeListBuilder.create()
					.texOffs(47, 32).addBox(-1, 0, -1, 2, 9, 2, new CubeDeformation(-0.25F)), PartPose.offset(0, 8.6F, 0));
		}
		for (int i = 0; i < 2; i++) {
			float side = i == 0 ? 1 : -1;
			PartDefinition tentacle = head.addOrReplaceChild("tentacle" + i, CubeListBuilder.create()
					.texOffs(56, 32).addBox(-0.5F, 0, -0.5F, 1, 14, 1), PartPose.offset(1.1F * side, 6, 0));
			tentacle.addOrReplaceChild("end", CubeListBuilder.create()
					.texOffs(62, 32).addBox(-0.5F, 0, -0.5F, 1, 13, 1)
					.texOffs(68, 32).addBox(-1.5F, 12, -1, 3, 7, 2), PartPose.offset(0, 13.8F, 0));
		}
		return LayerDefinition.create(mesh, 128, 64);
	}

	/** Heavy, with round fins along half its mantle, thick arms and hooks on the pads of its tentacles. */
	public static LayerDefinition createColossal() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = body(mesh, 12);
		PartDefinition mantle = body.addOrReplaceChild("mantle", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-7, -24, -7, 14, 24, 14)
				.texOffs(56, 0).addBox(-5, -28, -5, 10, 4, 10), PartPose.offset(0, 8, 0));
		mantle.addOrReplaceChild("left_fin", CubeListBuilder.create()
				.texOffs(64, 40).addBox(0, -8, -1, 8, 16, 2)
				.texOffs(84, 40).addBox(8, -5, -1, 4, 10, 2), PartPose.offset(6.5F, -17, 0));
		mantle.addOrReplaceChild("right_fin", CubeListBuilder.create().mirror()
				.texOffs(64, 40).addBox(-8, -8, -1, 8, 16, 2)
				.texOffs(84, 40).addBox(-12, -5, -1, 4, 10, 2), PartPose.offset(-6.5F, -17, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 40).addBox(-6, -0.5F, -6, 12, 9, 12, new CubeDeformation(-0.05F))
				.texOffs(48, 40).addBox(5.4F, 1, -4, 2, 6, 6)
				.texOffs(48, 40).mirror().addBox(-7.4F, 1, -4, 2, 6, 6)
				.mirror(false).texOffs(56, 64).addBox(-2.5F, -1, -8.5F, 5, 5, 3), PartPose.offset(0, 8, 0));
		for (int i = 0; i < ARMS; i++) {
			PartDefinition arm = head.addOrReplaceChild("arm" + i, CubeListBuilder.create()
					.texOffs(0, 64).addBox(-1.5F, 0, -1.5F, 3, 9, 3), around(i, 4.2F, 8));
			arm.addOrReplaceChild("end", CubeListBuilder.create()
					.texOffs(12, 64).addBox(-1.5F, 0, -1.5F, 3, 9, 3, new CubeDeformation(-0.4F)), PartPose.offset(0, 8.4F, 0));
		}
		for (int i = 0; i < 2; i++) {
			float side = i == 0 ? 1 : -1;
			PartDefinition tentacle = head.addOrReplaceChild("tentacle" + i, CubeListBuilder.create()
					.texOffs(24, 64).addBox(-1, 0, -1, 2, 15, 2), PartPose.offset(1.8F * side, 8, 0));
			tentacle.addOrReplaceChild("end", CubeListBuilder.create()
					.texOffs(32, 64).addBox(-1, 0, -1, 2, 13, 2, new CubeDeformation(-0.1F))
					.texOffs(40, 64).addBox(-2, 12, -1.5F, 4, 9, 3), PartPose.offset(0, 14.8F, 0));
		}
		return LayerDefinition.create(mesh, 128, 128);
	}

	/** It turns about its middle, which lies this far down. The ground is at 24. */
	private static PartDefinition body(MeshDefinition mesh, float middle) {
		return mesh.getRoot().addOrReplaceChild("whole", CubeListBuilder.create(), PartPose.offset(0, 24 - 24 * SCALE, 0).withScale(SCALE))
				.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0, middle, 0));
	}

	/** In a ring, each facing outwards. */
	private static PartPose around(int i, float radius, float y) {
		float angle = (i + 0.5F) * Mth.TWO_PI / ARMS;
		return PartPose.offsetAndRotation(Mth.sin(angle) * radius, y, Mth.cos(angle) * radius, 0, angle, 0);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		OpenSeaRenderState sea = OpenSeaRenderState.of(state);
		body.xRot += sea.tilt;
		float age = state.ageInTicks;
		float warning = sea.warning;
		float wrapping = sea.wrapping;
		float reaching = sea.reaching;
		float busy = Math.max(sea.jetting, Math.max(warning, wrapping));
		float stroke = sea.stroke * (1 - busy);
		for (int i = 0; i < ARMS; i++) {
			float idle = Mth.sin(age * 0.05F + state.phase + i * 1.9F);
			float struggle = Mth.sin(age * 0.5F + i * 2.3F) * wrapping;
			arms[i].xRot += (0.1F + 0.03F * idle) * (1 - busy) + 0.55F * stroke + 0.95F * warning + 0.02F * sea.jetting + 0.6F * wrapping + 0.12F * struggle;
			ends[i].xRot += (0.05F + 0.08F * idle) * (1 - busy) - 0.4F * stroke + (0.35F + 0.08F * Mth.sin(age * 0.3F + i)) * warning - (1.25F + 0.2F * struggle) * wrapping;
			ends[i].zRot += 0.06F * idle * (1 - busy);
		}
		for (int i = 0; i < 2; i++) {
			float side = i == 0 ? 1 : -1;
			float wave = Mth.sin(age * 0.06F + state.phase + i * 1.3F) * (1 - Math.max(reaching, busy * 0.7F));
			tentacles[i].xRot += 0.05F * wave;
			tentacles[i].zRot += side * (-0.03F - 0.05F * stroke - 0.5F * warning * (1 - reaching)) + 0.03F * wave;
			tentacleEnds[i].xRot += 0.1F * wave;
			tentacleEnds[i].zRot += side * 0.75F * warning * (1 - reaching) + 0.06F * wave;
			tentacles[i].yScale *= 1 + 0.2F * reaching;
		}
		// Water in, water out.
		float full = 1 + 0.05F * stroke - 0.07F * sea.jetting + 0.04F * warning;
		mantle.xScale *= full;
		mantle.zScale *= full;
		float flap = Mth.sin(age * (0.1F + 0.3F * sea.jetting) + state.phase) * (0.16F - 0.08F * sea.jetting);
		if (leftFin != null && rightFin != null) {
			leftFin.yRot += flap;
			rightFin.yRot -= flap;
		}
		if (fin != null) {
			fin.yRot += 0.5F * flap;
		}
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		OpenSeaRenderState stroke = new OpenSeaRenderState();
		stroke.stroke = 1;
		poses.put("swimming stroke", stroke);
		OpenSeaRenderState jetting = new OpenSeaRenderState();
		jetting.jetting = 1;
		poses.put("shooting off", jetting);
		OpenSeaRenderState warning = new OpenSeaRenderState();
		warning.warning = 1;
		warning.tilt = -1.2F;
		poses.put("warning", warning);
		OpenSeaRenderState reaching = new OpenSeaRenderState();
		reaching.reaching = 1;
		reaching.tilt = -1.5F;
		poses.put("grabbing", reaching);
		OpenSeaRenderState wrapping = new OpenSeaRenderState();
		wrapping.wrapping = 1;
		wrapping.tilt = -1.5F;
		poses.put("wrapped round something", wrapping);
		return poses;
	}
}
