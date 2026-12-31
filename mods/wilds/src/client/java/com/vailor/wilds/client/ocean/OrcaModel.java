package com.vailor.wilds.client.ocean;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.ocean.Orca;
import com.vailor.wilds.infrastructure.ocean.SeaAnimal.Stance;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Stout and blunt, with paddles for flippers. The bull's fin stands twice as tall. */
public class OrcaModel extends AnimalModel {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart tail;
	private final ModelPart tailEnd;
	private final ModelPart leftFlipper;
	private final ModelPart rightFlipper;
	private final ModelPart cowFin;
	private final ModelPart bullFin;

	public OrcaModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		jaw = head.getChild("jaw");
		tail = body.getChild("tail");
		tailEnd = tail.getChild("tail_end");
		leftFlipper = body.getChild("left_flipper");
		rightFlipper = body.getChild("right_flipper");
		cowFin = body.getChild("cow_fin");
		bullFin = body.getChild("bull_fin");
	}

	/** Texture positions match art/ocean.py. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-7, -7, -12, 14, 14, 15)
				.texOffs(58, 0).addBox(-6, -6.3F, 3, 12, 12, 10), PartPose.offset(0, 11, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 29).addBox(-5.5F, -5.6F, -9, 11, 10, 10), PartPose.offset(0, 0, -12));
		// The forehead rounds down to a blunt snout.
		head.addOrReplaceChild("melon", CubeListBuilder.create()
				.texOffs(42, 29).addBox(-4.5F, 0, -4, 9, 8, 5), PartPose.offsetAndRotation(0, -5.2F, -8.6F, 0.34F, 0, 0));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(72, 29).addBox(-4.5F, 0, -8.6F, 9, 2, 12), PartPose.offset(0, 4, -2));
		body.addOrReplaceChild("cow_fin", CubeListBuilder.create()
				.texOffs(42, 43).addBox(-1, -4, 0, 2, 5, 8)
				.texOffs(64, 44).addBox(-1, -8, 0, 2, 4, 5), PartPose.offsetAndRotation(0, -6.5F, -2, -0.45F, 0, 0));
		body.addOrReplaceChild("bull_fin", CubeListBuilder.create()
				.texOffs(102, 0).addBox(-1, -8, 0, 2, 9, 8)
				.texOffs(80, 44).addBox(-1, -17, 0, 2, 9, 5), PartPose.offsetAndRotation(0, -6.5F, -3, -0.18F, 0, 0));
		body.addOrReplaceChild("left_flipper", CubeListBuilder.create()
				.texOffs(44, 82).addBox(0, 0, 0, 12, 2, 8), PartPose.offsetAndRotation(6, 4, -9, 0, -0.5F, 0.6F));
		body.addOrReplaceChild("right_flipper", CubeListBuilder.create().mirror()
				.texOffs(44, 82).addBox(-12, 0, 0, 12, 2, 8), PartPose.offsetAndRotation(-6, 4, -9, 0, 0.5F, -0.6F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 60).addBox(-4.5F, -4.5F, 0, 9, 9, 13), PartPose.offset(0, -0.8F, 12));
		PartDefinition end = tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
				.texOffs(44, 60).addBox(-2.5F, -2.5F, 0, 5, 5, 10), PartPose.offset(0, -0.4F, 12.6F));
		end.addOrReplaceChild("left_fluke", CubeListBuilder.create()
				.texOffs(74, 60).addBox(0, -0.5F, -2, 12, 1, 8), PartPose.offsetAndRotation(0, 0, 8, 0, -0.45F, 0));
		end.addOrReplaceChild("right_fluke", CubeListBuilder.create().mirror()
				.texOffs(74, 60).addBox(-12, -0.5F, -2, 12, 1, 8), PartPose.offsetAndRotation(0, 0, 8, 0, 0.45F, 0));
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		bullFin.visible = state.variant == Orca.BULL && !state.isBaby;
		cowFin.visible = !bullFin.visible;
		// Whales beat their tails up and down, not from side to side like fish.
		float effort = Math.min(1, state.walkAnimationSpeed);
		float speed = 0.12F + 0.14F * effort;
		float width = 0.12F + 0.2F * effort;
		body.xRot += Mth.sin(state.ageInTicks * speed) * width * 0.25F;
		tail.xRot += Mth.sin(state.ageInTicks * speed - 0.9F) * width;
		tailEnd.xRot += Mth.sin(state.ageInTicks * speed - 1.8F) * width * 1.3F;
		leftFlipper.zRot += Mth.sin(state.ageInTicks * 0.07F) * 0.1F;
		rightFlipper.zRot -= Mth.sin(state.ageInTicks * 0.07F) * 0.1F;
		float leap = OceanRenderState.in(state, Stance.LEAPING);
		body.zRot += 0.35F * leap;
		leftFlipper.zRot -= 0.8F * leap;
		rightFlipper.zRot += 0.8F * leap;
		jaw.xRot += 0.02F + 0.6F * state.bite;
		head.xRot -= 0.25F * state.bite;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		AnimalRenderState bull = new AnimalRenderState();
		bull.variant = Orca.BULL;
		poses.put("bull", bull);
		poses.put("leaping", OceanRenderState.posing(Stance.LEAPING));
		return poses;
	}
}
