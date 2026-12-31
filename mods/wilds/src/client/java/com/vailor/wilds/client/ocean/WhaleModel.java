package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.ocean.SeaAnimal.Stance;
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
 * A humpback, known by its long white-edged flippers and its grooved throat. Drawn at twice the
 * usual size, as the game does with ghasts, so it is eleven blocks from snout to flukes.
 */
public class WhaleModel extends AnimalModel {
	private static final float SCALE = 2;
	private final ModelPart body;
	private final ModelPart jaw;
	private final ModelPart tail;
	private final ModelPart tailEnd;
	private final ModelPart leftFlipper;
	private final ModelPart rightFlipper;
	/** Of a narwhal bull. */
	private final @Nullable ModelPart tusk;

	public WhaleModel(ModelPart root) {
		super(root);
		body = root.getChild("whole").getChild("body");
		jaw = body.getChild("head").getChild("jaw");
		tail = body.getChild("tail");
		tailEnd = tail.getChild("tail_end");
		leftFlipper = body.getChild("left_flipper");
		rightFlipper = body.getChild("right_flipper");
		ModelPart head = body.getChild("head");
		tusk = head.hasChild("tusk") ? head.getChild("tusk") : null;
	}

	/** Texture positions match art/ocean.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		// The ground is at 24, and has to stay there.
		PartDefinition whole = mesh.getRoot().addOrReplaceChild("whole", CubeListBuilder.create(),
				PartPose.offset(0, 24 - 24 * SCALE, 0).withScale(SCALE));
		PartDefinition body = whole.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-10, -9, -14, 20, 17, 18)
				.texOffs(76, 0).addBox(-8.5F, -8.4F, 4, 17, 15, 11), PartPose.offset(0, 11, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 45).addBox(-9, -8, -20, 18, 9, 20), PartPose.offset(0, 0, -14));
		// Flat on top and running down to a point, as a rorqual's is.
		head.addOrReplaceChild("snout", CubeListBuilder.create()
				.texOffs(152, 0).addBox(-7, 0, -7, 14, 7, 8), PartPose.offsetAndRotation(0, -7.6F, -19, 0.22F, 0, 0));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(76, 45).addBox(-9, 0, -20, 18, 8, 20, new CubeDeformation(0.3F))
				.texOffs(152, 15).addBox(-7, 0, -24.6F, 14, 6, 6, new CubeDeformation(0.3F)), PartPose.offset(0, 1, 0));
		body.addOrReplaceChild("fin", CubeListBuilder.create()
				.texOffs(136, 0).addBox(-1, -4, 0, 2, 4, 6), PartPose.offsetAndRotation(0, -8.5F, 7, -0.35F, 0, 0));
		body.addOrReplaceChild("left_flipper", CubeListBuilder.create()
				.texOffs(104, 84).addBox(0, 0, 0, 24, 2, 7), PartPose.offsetAndRotation(9, 4, -11, 0, -0.65F, 0.5F));
		body.addOrReplaceChild("right_flipper", CubeListBuilder.create().mirror()
				.texOffs(104, 84).addBox(-24, 0, 0, 24, 2, 7), PartPose.offsetAndRotation(-9, 4, -11, 0, 0.65F, -0.5F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 74).addBox(-6.5F, -6.5F, 0, 13, 12, 16), PartPose.offset(0, -1.2F, 14));
		flukes(tail);
		return LayerDefinition.create(mesh, 256, 256);
	}

	private static void flukes(PartDefinition tail) {
		PartDefinition end = tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
				.texOffs(60, 74).addBox(-3.5F, -3, 0, 7, 6, 14), PartPose.offset(0, -1, 14));
		end.addOrReplaceChild("left_fluke", CubeListBuilder.create()
				.texOffs(104, 74).addBox(0, -0.5F, -2, 17, 1, 9), PartPose.offsetAndRotation(0, 0, 12, 0, -0.4F, 0));
		end.addOrReplaceChild("right_fluke", CubeListBuilder.create().mirror()
				.texOffs(104, 74).addBox(-17, -0.5F, -2, 17, 1, 9), PartPose.offsetAndRotation(0, 0, 12, 0, 0.4F, 0));
	}

	/** All forehead, with a narrow jaw below and a low hump instead of a fin. */
	public static LayerDefinition createSpermWhale() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition whole = mesh.getRoot().addOrReplaceChild("whole", CubeListBuilder.create(),
				PartPose.offset(0, 24 - 24 * SCALE, 0).withScale(SCALE));
		PartDefinition body = whole.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-9, -9, -14, 18, 17, 18)
				.texOffs(76, 0).addBox(-7.5F, -8.2F, 4, 15, 14, 11), PartPose.offset(0, 13, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 150).addBox(-7.5F, -9.6F, -24, 15, 14, 24, new CubeDeformation(0.05F)), PartPose.offset(0, 0, -14));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(82, 45).addBox(-2.5F, 0, -19, 5, 3, 20)
				.texOffs(136, 45).addBox(-2, -1, -18.5F, 4, 1, 16), PartPose.offset(0, 4.6F, 0));
		body.addOrReplaceChild("fin", CubeListBuilder.create()
				.texOffs(136, 0).addBox(-1.5F, -2, 0, 3, 3, 7), PartPose.offset(0, -8.2F, 6));
		body.addOrReplaceChild("left_flipper", CubeListBuilder.create()
				.texOffs(104, 84).addBox(0, 0, 0, 11, 2, 7), PartPose.offsetAndRotation(8.5F, 5, -11, 0, -0.5F, 0.5F));
		body.addOrReplaceChild("right_flipper", CubeListBuilder.create().mirror()
				.texOffs(104, 84).addBox(-11, 0, 0, 11, 2, 7), PartPose.offsetAndRotation(-8.5F, 5, -11, 0, 0.5F, -0.5F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 86).addBox(-5.5F, -6, 0, 11, 11, 16), PartPose.offset(0, -1.6F, 14));
		flukes(tail);
		return LayerDefinition.create(mesh, 256, 256);
	}

	/** Small and round-headed. The male carries one long twisted tusk. */
	public static LayerDefinition createNarwhal() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition whole = mesh.getRoot().addOrReplaceChild("whole", CubeListBuilder.create(), PartPose.ZERO);
		PartDefinition body = whole.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5.5F, -5, -9, 11, 10, 13)
				.texOffs(50, 0).addBox(-4.5F, -4.4F, 4, 9, 8, 8), PartPose.offset(0, 17, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 24).addBox(-4, -4.2F, -7, 8, 6, 7), PartPose.offset(0, 0, -9));
		head.addOrReplaceChild("tusk", CubeListBuilder.create()
				.texOffs(32, 24).addBox(-0.5F, 0, -21, 1, 1, 14), PartPose.ZERO);
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(64, 24).addBox(-3.5F, 0, -6.5F, 7, 2, 7), PartPose.offset(0, 1.8F, 0));
		body.addOrReplaceChild("fin", CubeListBuilder.create()
				.texOffs(94, 24).addBox(-0.5F, -0.6F, 0, 1, 1, 8), PartPose.offset(0, -4.6F, 0));
		body.addOrReplaceChild("left_flipper", CubeListBuilder.create()
				.texOffs(84, 0).addBox(0, 0, 0, 6, 1, 4), PartPose.offsetAndRotation(5, 3, -7, 0, -0.5F, 0.4F));
		body.addOrReplaceChild("right_flipper", CubeListBuilder.create().mirror()
				.texOffs(84, 0).addBox(-6, 0, 0, 6, 1, 4), PartPose.offsetAndRotation(-5, 3, -7, 0, 0.5F, -0.4F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 42).addBox(-3, -3, 0, 6, 6, 9), PartPose.offset(0, -0.8F, 11.4F));
		PartDefinition end = tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
				.texOffs(32, 42).addBox(-1.5F, -1.5F, 0, 3, 3, 6), PartPose.offset(0, -0.4F, 8.4F));
		end.addOrReplaceChild("left_fluke", CubeListBuilder.create()
				.texOffs(64, 42).addBox(0, -0.5F, -1, 7, 1, 5), PartPose.offsetAndRotation(0, 0, 4, 0, -0.35F, 0));
		end.addOrReplaceChild("right_fluke", CubeListBuilder.create().mirror()
				.texOffs(64, 42).addBox(-7, -0.5F, -1, 7, 1, 5), PartPose.offsetAndRotation(0, 0, 4, 0, 0.35F, 0));
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float calm = 1 - 0.8F * state.rest;
		float beat = state.ageInTicks * 0.055F;
		body.xRot += Mth.sin(beat) * 0.03F * calm;
		tail.xRot += Mth.sin(beat - 0.9F) * 0.14F * calm;
		tailEnd.xRot += Mth.sin(beat - 1.8F) * 0.24F * calm;
		leftFlipper.zRot += Mth.sin(beat * 0.7F) * 0.14F * calm;
		rightFlipper.zRot -= Mth.sin(beat * 0.7F) * 0.14F * calm;
		float leap = OceanRenderState.in(state, Stance.LEAPING);
		body.zRot += 0.9F * leap;
		leftFlipper.zRot -= 1.1F * leap;
		rightFlipper.zRot += 1.1F * leap;
		leftFlipper.yRot += 0.4F * leap;
		rightFlipper.yRot -= 0.4F * leap;
		jaw.xRot += 0.02F + 0.45F * state.bite;
		if (tusk != null) {
			tusk.visible = state.variant == 0 && !state.isBaby;
			// Nose out of the water, swaying against the other's tusk.
			float crossing = OceanRenderState.in(state, Stance.WARNING);
			body.xRot -= 0.45F * crossing;
			body.zRot += (0.25F + 0.15F * Mth.sin(state.ageInTicks * 0.12F)) * crossing;
		}
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		poses.put("leaping", OceanRenderState.posing(Stance.LEAPING));
		poses.put("crossing", OceanRenderState.posing(Stance.WARNING));
		return poses;
	}
}
