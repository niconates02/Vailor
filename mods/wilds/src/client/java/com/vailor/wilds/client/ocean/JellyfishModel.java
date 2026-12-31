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

/** Shaped after the squid. A bell that opens slowly and closes quickly, with a clear rim. Arms and tentacles trail behind the beat. */
public class JellyfishModel extends AnimalModel {
	private static final int TENTACLES = 8;
	private static final int ARMS = 4;
	/** How long the upper and the lower half of each tentacle is. */
	private static final int[][] LENGTHS = {{5, 7}, {4, 4}, {5, 5}, {4, 6}, {5, 8}, {4, 5}, {5, 6}, {4, 3}};
	private final ModelPart body;
	private final ModelPart rim;
	private final ModelPart[] tentacles = new ModelPart[TENTACLES];
	private final ModelPart[] ends = new ModelPart[TENTACLES];
	private final ModelPart[] arms = new ModelPart[ARMS];

	public JellyfishModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		rim = body.getChild("rim");
		for (int i = 0; i < TENTACLES; i++) {
			tentacles[i] = body.getChild("tentacle" + i);
			ends[i] = tentacles[i].getChild("end");
		}
		for (int i = 0; i < ARMS; i++) {
			arms[i] = body.getChild("arm" + i);
		}
	}

	/** Texture positions match art/open_sea.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -5, -5, 10, 6, 10)
				.texOffs(0, 32).addBox(-4, -6, -4, 8, 1, 8), PartPose.offset(0, 10, 0));
		body.addOrReplaceChild("rim", CubeListBuilder.create()
				.texOffs(0, 16).addBox(-6, -1, -6, 12, 3, 12), PartPose.ZERO);
		// Turned like the squid's: xRot swings each one outwards.
		for (int i = 0; i < TENTACLES; i++) {
			float angle = (i + 0.5F) * Mth.TWO_PI / TENTACLES;
			PartDefinition tentacle = body.addOrReplaceChild("tentacle" + i, CubeListBuilder.create()
					.texOffs(40, 0).addBox(-0.5F, 0, -0.5F, 1, LENGTHS[i][0], 1), PartPose.offsetAndRotation(Mth.sin(angle) * 4.6F, 0.8F, Mth.cos(angle) * 4.6F, 0, angle, 0));
			tentacle.addOrReplaceChild("end", CubeListBuilder.create()
					.texOffs(52, 0).addBox(-0.5F, -0.3F, -0.5F, 1, LENGTHS[i][1], 1, new CubeDeformation(-0.08F)), PartPose.offset(0, LENGTHS[i][0], 0));
		}
		for (int i = 0; i < ARMS; i++) {
			float angle = i * Mth.TWO_PI / ARMS;
			body.addOrReplaceChild("arm" + i, CubeListBuilder.create()
					.texOffs(44, 0).addBox(-1, 0, -1, 2, 7, 2), PartPose.offsetAndRotation(Mth.sin(angle) * 1.8F, 0.9F, Mth.cos(angle) * 1.8F, 0, angle, 0));
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float beat = state.ageInTicks * 0.09F + state.phase;
		float asked = OpenSeaRenderState.of(state).squeeze;
		// Closes in the first third of a beat and takes the rest to open again.
		float squeeze = asked >= 0 ? asked : pulse(beat);
		float lagging = asked >= 0 ? asked : pulse(beat - 0.9F);
		float last = asked >= 0 ? asked : pulse(beat - 1.8F);
		body.xScale *= 1 - 0.14F * squeeze;
		body.zScale *= 1 - 0.14F * squeeze;
		body.yScale *= 1 + 0.14F * squeeze;
		body.y -= 1.5F * squeeze;
		rim.xScale *= 1.04F - 0.12F * squeeze;
		rim.zScale *= 1.04F - 0.12F * squeeze;
		for (int i = 0; i < TENTACLES; i++) {
			tentacles[i].xRot += 0.34F - 0.4F * lagging + Mth.sin(beat - i * 1.7F) * 0.08F;
			// The lower half hangs back towards the middle, each a little differently, and follows later.
			ends[i].xRot += -0.42F - 0.12F * (i * 3 % 4) + 0.5F * last + Mth.sin(beat - 1.1F - i * 1.7F) * 0.14F;
			ends[i].zRot += Mth.sin(beat * 0.6F - i * 2.3F) * 0.16F;
		}
		for (int i = 0; i < ARMS; i++) {
			arms[i].xRot += 0.12F - 0.12F * lagging + Mth.sin(beat * 0.7F - i * 1.3F) * 0.06F;
		}
	}

	private static float pulse(float beat) {
		float at = Mth.positiveModulo(beat, Mth.TWO_PI) / Mth.TWO_PI;
		return at < 0.3F ? Mth.sin(at / 0.3F * Mth.HALF_PI) : 0.5F + 0.5F * Mth.cos((at - 0.3F) / 0.7F * Mth.PI);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		for (int i = 0; i <= 1; i++) {
			OpenSeaRenderState state = new OpenSeaRenderState();
			state.squeeze = i;
			poses.put(i == 0 ? "bell open" : "bell squeezed", state);
		}
		return poses;
	}
}
