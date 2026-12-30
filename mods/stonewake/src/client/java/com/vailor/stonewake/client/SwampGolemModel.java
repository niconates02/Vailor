package com.vailor.stonewake.client;

import com.vailor.stonewake.StonewakeMod;
import java.util.List;
import net.minecraft.client.model.animal.golem.IronGolemModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import net.minecraft.util.Mth;

/** What an iron golem would be if a swamp had made it: one arm swollen with mud, roots out of its back. */
final class SwampGolemModel extends IronGolemModel {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(StonewakeMod.id("swamp_golem"), "main");
	/** How far it goes down, so that only its back and its eyes show. */
	private static final float DEPTH = 25;
	private static final float HEAD_DEEPER = 6;
	/** What is left of the chest and the arms above the ground then, and a little more for ground that is not even. */
	private static final float CHEST_LEFT = 9;
	private static final float ARM_LEFT = CHEST_LEFT + 0.5F;
	/** The parts of a blow: raised as high as it goes, and then on the ground, when the server deals the damage. */
	private static final float SWING_TICKS = 20;
	private static final float TOP = 0.36F;
	private static final float HIT = 0.5F;
	private static final float RAISED = -2.4F;
	private static final float LANDED = -0.7F;

	private final ModelPart head;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	/** Whole, and as a mound. Not every place has ground that would hide what is in it: a page of a book has none. */
	private final List<ModelPart> whole;
	private final List<ModelPart> mound;
	private final List<ModelPart> cut;

	SwampGolemModel(ModelPart root) {
		super(root);
		head = root.getChild("head");
		rightArm = root.getChild("right_arm");
		leftArm = root.getChild("left_arm");
		ModelPart body = root.getChild("body");
		cut = List.of(body, rightArm, leftArm);
		mound = cut.stream().map(part -> part.getChild("mound")).toList();
		whole = List.of(root.getChild("right_leg"), root.getChild("left_leg"), rightArm.getChild("mud"), body.getChild("vine_a"), body.getChild("vine_b"));
	}

	static LayerDefinition createLayer() {
		return createBodyLayer().apply(mesh -> {
			PartDefinition root = mesh.getRoot();
			PartDefinition body = root.getChild("body");
			root.getChild("right_arm").addOrReplaceChild("mud", CubeListBuilder.create()
					.texOffs(84, 0).addBox(-13.5F, -2.5F, -3.5F, 5, 30, 7, new CubeDeformation(0.4F)), PartPose.ZERO);
			CubeListBuilder branch = CubeListBuilder.create()
					.texOffs(84, 40).addBox(-1, -8, -1, 2, 9, 2)
					.texOffs(92, 40).addBox(1, -7, 0, 3, 4, 0);
			body.addOrReplaceChild("branch_a", branch, PartPose.offsetAndRotation(5, -1.5F, 2, -0.5F, 0.4F, 0.35F));
			body.addOrReplaceChild("branch_b", branch, PartPose.offsetAndRotation(-3, -1.5F, 3, -0.8F, 2.6F, 0.2F));
			CubeListBuilder vine = CubeListBuilder.create()
					.texOffs(84, 52).addBox(-3, 0, 0, 6, 8, 0);
			body.addOrReplaceChild("vine_a", vine, PartPose.offset(5, 9.5F, -6.1F));
			body.addOrReplaceChild("vine_b", vine, PartPose.offset(-4, 9.5F, 5.1F));
			// The upper ends of the game's boxes, with the same pixels on them.
			body.addOrReplaceChild("mound", CubeListBuilder.create()
					.texOffs(0, 40).addBox(-9, -2, -6, 18, CHEST_LEFT, 11), PartPose.ZERO);
			root.getChild("right_arm").addOrReplaceChild("mound", CubeListBuilder.create()
					.texOffs(60, 21).addBox(-13, -2.5F, -3, 4, ARM_LEFT, 6)
					.texOffs(84, 0).addBox(-13.5F, -2.5F, -3.5F, 5, ARM_LEFT, 7, new CubeDeformation(0.4F)), PartPose.ZERO);
			root.getChild("left_arm").addOrReplaceChild("mound", CubeListBuilder.create()
					.texOffs(60, 58).addBox(9, -2.5F, -3, 4, ARM_LEFT, 6), PartPose.ZERO);
			return mesh;
		});
	}

	@Override
	public void setupAnim(IronGolemRenderState state) {
		super.setupAnim(state);
		float sunk = ((SwampGolemRenderState) state).sunk;
		if (state.attackTicksRemaining > 0) {
			// The heavy arm alone: slowly up, down in a moment, slowly up from the ground again.
			float blow = 1 - state.attackTicksRemaining / SWING_TICKS;
			if (blow < TOP) {
				rightArm.xRot = RAISED * Mth.smoothstep(blow / TOP);
			} else if (blow < HIT) {
				rightArm.xRot = Mth.lerp(Mth.square((blow - TOP) / (HIT - TOP)), RAISED, LANDED);
			} else {
				rightArm.xRot = LANDED * (1 - Mth.smoothstep((blow - HIT) / (1 - HIT)));
			}
			leftArm.xRot = 0;
		}
		boolean lies = sunk >= 1;
		whole.forEach(part -> part.visible = !lies);
		cut.forEach(part -> part.skipDraw = lies);
		mound.forEach(part -> part.visible = lies);
		root().y += DEPTH * sunk;
		head.y += HEAD_DEEPER * sunk;
		head.xRot *= 1 - sunk;
	}
}
