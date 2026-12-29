package com.vailor.wilds.client;

import com.vailor.wilds.WildsMod;
import com.vailor.wilds.domain.HerdMood;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** The neck and head move separately, so posture shows the herd's mood from a distance. */
public class ThrumhornModel extends EntityModel<ThrumhornRenderState> {
	private static final Identifier ID = Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, "thrumhorn");
	public static final ModelLayerLocation ADULT = new ModelLayerLocation(ID, "main");
	public static final ModelLayerLocation BABY = new ModelLayerLocation(ID, "baby");

	private static final float NECK_AT_REST = 0.45F;
	private static final float NECK_GRAZING = 2.2F;
	private static final float NECK_WATCHING = 0.05F;
	private static final float NECK_FLEEING = 0.95F;
	private static final float NECK_DEFENDING = 1.35F;

	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart tail;
	private final ModelPart leftFrontLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightHindLeg;

	public ThrumhornModel(ModelPart root) {
		super(root);
		neck = root.getChild("neck");
		head = neck.getChild("head");
		leftEar = head.getChild("left_ear");
		rightEar = head.getChild("right_ear");
		tail = root.getChild("tail");
		leftFrontLeg = root.getChild("left_front_leg");
		rightFrontLeg = root.getChild("right_front_leg");
		leftHindLeg = root.getChild("left_hind_leg");
		rightHindLeg = root.getChild("right_hind_leg");
	}

	/** Texture positions match art/make_textures.py. */
	public static LayerDefinition createLayer(boolean baby) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, 6, -9, 10, 9, 18), PartPose.ZERO);
		// Highest over the shoulders, sinking into the back.
		root.addOrReplaceChild("hump", CubeListBuilder.create()
				.texOffs(56, 0).addBox(-4, 0, 0, 8, 4, 8), PartPose.offsetAndRotation(0, 3, -8.7F, -0.3F, 0, 0));
		root.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(12, 27).addBox(-1, 0, 0, 2, 7, 1), PartPose.offsetAndRotation(0, 7, 9, 0.2F, 0, 0));

		PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(56, 13).addBox(-2, -10, -2, 4, 10, 4)
				.texOffs(72, 13).addBox(-2, -8, -5, 4, 4, 3), PartPose.offsetAndRotation(0, 9, -8, NECK_AT_REST, 0, 0));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(90, 0).addBox(-2.5F, -4, -3, 5, 5, 5)
				.texOffs(110, 0).addBox(-2, -2.2F, -6.5F, 4, 3, 4), PartPose.offset(0, -9, 0));
		if (!baby) {
			head.addOrReplaceChild("left_horn", CubeListBuilder.create()
					.texOffs(86, 13).addBox(0, -2, -1.5F, 6, 2, 3)
					.texOffs(104, 13).addBox(4, -7, -1.5F, 2, 5, 3), PartPose.offset(1.5F, -3, 0));
			head.addOrReplaceChild("right_horn", CubeListBuilder.create().mirror()
					.texOffs(86, 13).addBox(-6, -2, -1.5F, 6, 2, 3)
					.texOffs(104, 13).addBox(-6, -7, -1.5F, 2, 5, 3), PartPose.offset(-1.5F, -3, 0));
		}
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(86, 19).addBox(0, -0.5F, -1, 3, 1, 2), PartPose.offset(2.5F, -1.5F, 0.5F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror()
				.texOffs(86, 19).addBox(-3, -0.5F, -1, 3, 1, 2), PartPose.offset(-2.5F, -1.5F, 0.5F));

		CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 27).addBox(-1.5F, 0, -1.5F, 3, 10, 3);
		CubeListBuilder mirrored = CubeListBuilder.create().mirror().texOffs(0, 27).addBox(-1.5F, 0, -1.5F, 3, 10, 3);
		root.addOrReplaceChild("left_front_leg", leg, PartPose.offset(3.2F, 14, -6.5F));
		root.addOrReplaceChild("right_front_leg", mirrored, PartPose.offset(-3.2F, 14, -6.5F));
		leg.texOffs(24, 27).addBox(-2, -3, -2, 4, 7, 5);
		mirrored.texOffs(24, 27).addBox(-2, -3, -2, 4, 7, 5);
		root.addOrReplaceChild("left_hind_leg", leg, PartPose.offset(3.2F, 14, 7));
		root.addOrReplaceChild("right_hind_leg", mirrored, PartPose.offset(-3.2F, 14, 7));

		LayerDefinition layer = LayerDefinition.create(mesh, 128, 64);
		return baby ? layer.apply(MeshTransformer.scaling(0.55F)) : layer;
	}

	@Override
	public void setupAnim(ThrumhornRenderState state) {
		super.setupAnim(state);
		float neckPitch = switch (state.mood) {
			case GRAZING -> NECK_AT_REST;
			case WATCHING -> NECK_WATCHING;
			case FLEEING -> NECK_FLEEING;
			case DEFENDING -> NECK_DEFENDING;
		};
		// The skull stays level with the view, whatever the neck does, except when cropping or charging.
		float skullPitch = state.xRot * Mth.DEG_TO_RAD + (state.mood == HerdMood.DEFENDING ? 0.7F : 0);
		neckPitch = Mth.lerp(state.headDown, neckPitch, NECK_GRAZING);
		skullPitch = Mth.lerp(state.headDown, skullPitch, 1.1F + 0.12F * Mth.sin(state.ageInTicks * 0.45F));
		neck.xRot = neckPitch;
		neck.yRot = state.yRot * Mth.DEG_TO_RAD * 0.4F * (1 - state.headDown);
		head.xRot = skullPitch - neckPitch;
		head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6F * (1 - state.headDown);

		// Ears: relaxed and flicking, pricked, or pinned back.
		float ear = switch (state.mood) {
			case GRAZING -> 0.35F + Math.max(0, Mth.sin(state.ageInTicks * 0.09F) - 0.9F) * 4;
			case WATCHING -> -0.6F;
			case FLEEING, DEFENDING -> 0.2F;
		};
		float pinned = state.mood.isReacting() ? 0.9F : 0;
		leftEar.zRot = ear;
		rightEar.zRot = -ear;
		leftEar.yRot = -pinned;
		rightEar.yRot = pinned;

		float swing = state.walkAnimationPos * 0.6662F;
		float reach = 1.2F * state.walkAnimationSpeed;
		rightHindLeg.xRot = Mth.cos(swing) * reach;
		leftHindLeg.xRot = Mth.cos(swing + Mth.PI) * reach;
		rightFrontLeg.xRot = Mth.cos(swing + Mth.PI) * reach;
		leftFrontLeg.xRot = Mth.cos(swing) * reach;
		tail.xRot = 0.2F + (state.mood == HerdMood.FLEEING ? 1.1F : 0);
		tail.zRot = state.mood.isSilent() ? 0 : Mth.sin(state.ageInTicks * 0.12F) * 0.25F;
	}
}
