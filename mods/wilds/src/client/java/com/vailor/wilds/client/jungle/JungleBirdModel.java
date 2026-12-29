package com.vailor.wilds.client.jungle;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.pets.PetModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** One skeleton for both birds: the macaw has the hooked beak and endless tail, the toucan the huge bill. */
public class JungleBirdModel extends PetModel {
	private static final float STANDS = 0.85F;
	private static final float PERCHES = 0.4F;
	private static final float FLIES = 1.4F;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftTip;
	private final ModelPart rightTip;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public JungleBirdModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		tail = body.getChild("tail");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftTip = leftWing.getChild("wing").getChild("tip");
		rightTip = rightWing.getChild("wing").getChild("tip");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	/** Texture positions match art/jungle.py. */
	public static LayerDefinition createMacaw() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = frame(root);
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 14).addBox(-1.5F, 0, -0.5F, 3, 7, 1)
				.texOffs(8, 14).addBox(-1, 7, -0.4F, 2, 8, 1), PartPose.offsetAndRotation(0, 6.5F, 0.9F, 0.42F, 0, 0));
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(20, 0).addBox(-2, -4.5F, -3, 4, 5, 5)
				.texOffs(38, 0).addBox(-1, -4, -6, 2, 2, 3)
				.texOffs(38, 5).addBox(-1, -2, -6, 2, 2, 1)
				.texOffs(46, 5).addBox(-1, -2, -4.6F, 2, 1, 2), PartPose.offset(0, 14.5F, -2.5F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	/** Texture positions match art/jungle.py. */
	public static LayerDefinition createToucan() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = frame(root);
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 14).addBox(-1.5F, 0, -0.5F, 3, 6, 1), PartPose.offsetAndRotation(0, 6.5F, 0.9F, 0.15F, 0, 0));
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(20, 0).addBox(-2, -4.5F, -3, 4, 5, 5)
				.texOffs(38, 0).addBox(-1, -4.5F, -10, 2, 3, 7)
				.texOffs(38, 10).addBox(-1, -1.5F, -9, 2, 1, 6)
				.texOffs(56, 0).addBox(-1, -3.5F, -11, 2, 3, 1), PartPose.offset(0, 14.5F, -2.5F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static PartDefinition frame(PartDefinition root) {
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2.5F, -1, -2.5F, 5, 8, 5), PartPose.offsetAndRotation(0, 15, -2, STANDS, 0, 0));
		wing(body, "left_wing", 1);
		wing(body, "right_wing", -1);
		CubeListBuilder leg = CubeListBuilder.create()
				.texOffs(0, 26).addBox(-0.5F, 0, -0.5F, 1, 4, 1)
				.texOffs(4, 26).addBox(-1, 3.9F, -2, 2, 0, 3);
		root.addOrReplaceChild("left_leg", leg, PartPose.offset(1.3F, 20, 1));
		root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.3F, 20, 1));
		return body;
	}

	/** The outer part beats up and down, the inner one unfolds. */
	private static void wing(PartDefinition body, String name, int side) {
		PartDefinition shoulder = body.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(2.5F * side, 0, 0));
		PartDefinition wing = shoulder.addOrReplaceChild("wing", CubeListBuilder.create().mirror(side < 0)
				.texOffs(16, 14).addBox(side > 0 ? 0 : -1, 0, -2, 1, 7, 4), PartPose.ZERO);
		wing.addOrReplaceChild("tip", CubeListBuilder.create().mirror(side < 0)
				.texOffs(28, 14).addBox(side > 0 ? 0 : -1, 0, -1.5F, 1, 6, 3), PartPose.offsetAndRotation(0, 6, 0.4F, 0, 0, 0));
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		look(head, state);
		float spread = spread(state);
		boolean onShoulder = isOnShoulder(state);
		body.xRot = Mth.lerp(spread, onShoulder ? PERCHES : STANDS, FLIES);
		tail.xRot = Mth.lerp(spread, onShoulder ? 0.1F : tail.xRot, 0.05F);
		float beat = Mth.cos(state.ageInTicks * 0.75F);
		unfold(leftWing, leftTip, spread, beat, 1);
		unfold(rightWing, rightTip, spread, beat, -1);
		float lift = spread * beat * 0.8F;
		body.y += lift;
		head.y += lift + 1.5F * spread;
		head.z -= 1.5F * spread;
		leftLeg.xRot += 1.3F * spread;
		rightLeg.xRot += 1.3F * spread;
		leftLeg.y -= 1.5F * spread;
		rightLeg.y -= 1.5F * spread;

		float step = Mth.cos(state.walkAnimationPos * 0.9F) * state.walkAnimationSpeed * (1 - spread);
		leftLeg.xRot += step;
		rightLeg.xRot -= step;
		body.zRot += step * 0.08F;
		// A curious tilt of the head now and then, and a nod when it bites or calls.
		head.zRot += Math.max(0, Mth.sin(state.ageInTicks * 0.05F) - 0.8F) * 1.6F * (1 - spread);
		head.xRot += 0.6F * state.bite;
		// Settles down with its feathers over its feet.
		float settled = onShoulder ? 0 : state.rest * (1 - spread);
		for (ModelPart part : new ModelPart[] {body, head}) {
			part.y += 2 * settled;
		}
		tail.xRot += 0.3F * settled;
	}

	private static void unfold(ModelPart shoulder, ModelPart tip, float spread, float beat, int side) {
		ModelPart wing = shoulder.getChild("wing");
		wing.yRot = Mth.HALF_PI * spread * side;
		wing.zRot = -Mth.HALF_PI * spread * side;
		shoulder.yRot = beat * 0.75F * spread * side;
		tip.xRot = beat * 0.3F * spread;
	}
}
