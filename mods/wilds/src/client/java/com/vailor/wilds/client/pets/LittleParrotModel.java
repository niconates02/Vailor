package com.vailor.wilds.client.pets;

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

/** The parrot of the game made small and round. A cockatiel has a crest, which it raises. Texture positions match art/new_pets.py. */
public final class LittleParrotModel extends PetModel {
	private static final float STANDS = 0.49F;
	private static final float FLIES = 1.2F;
	private static final float CREST_DOWN = -1;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart crest;
	private final ModelPart leftWing;
	private final ModelPart rightWing;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public LittleParrotModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		// Not named "tail": it does not wag.
		tail = body.getChild("tail_feathers");
		crest = head.getChild("crest");
		leftWing = body.getChild("left_wing");
		rightWing = body.getChild("right_wing");
		leftLeg = root.getChild("left_leg");
		rightLeg = root.getChild("right_leg");
	}

	public static LayerDefinition createBudgie() {
		return create(6, false);
	}

	public static LayerDefinition createCockatiel() {
		return create(8, true);
	}

	private static LayerDefinition create(int tail, boolean crested) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-1.5F, 0, -1.5F, 3, 6, 3), PartPose.offsetAndRotation(0, 16.7F, -2.4F, STANDS, 0, 0));
		body.addOrReplaceChild("tail_feathers", CubeListBuilder.create()
				.texOffs(24, 0).addBox(-1, 0, -0.5F, 2, tail, 1), PartPose.offsetAndRotation(0, 5.2F, 0.9F, 0.55F, 0, 0));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 10).addBox(-1.5F, -2.5F, -1.5F, 3, 3, 3)
				.texOffs(12, 10).addBox(-0.5F, -0.9F, -2.3F, 1, 1, 1), PartPose.offset(0, 16.4F, -2.5F));
		CubeListBuilder feathers = CubeListBuilder.create();
		head.addOrReplaceChild("crest", crested ? feathers.texOffs(20, 9).addBox(-0.5F, -4, -1, 1, 4, 3) : feathers,
				PartPose.offset(0, -2.3F, -0.6F));
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			body.addOrReplaceChild(name + "wing", CubeListBuilder.create().texOffs(12, 0).mirror(side < 0)
					.addBox(side > 0 ? 0 : -1, 0, -1.5F, 1, 6, 3), PartPose.offsetAndRotation(side * 1.45F, 0.6F, 0.3F, 0.16F, 0, 0));
			root.addOrReplaceChild(name + "leg", CubeListBuilder.create().texOffs(12, 13).mirror(side < 0)
					.addBox(-0.5F, 0, -0.5F, 1, 2, 1), PartPose.offset(side * 0.8F, 22, 0));
		}
		return LayerDefinition.create(mesh, 32, 32);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		PetRenderState raised = new PetRenderState();
		raised.crest = 1;
		poses.put("crest raised", raised);
		PetRenderState asleep = new PetRenderState();
		asleep.lying = true;
		asleep.rest = 1;
		poses.put("lying", asleep);
		return poses;
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		if (state.isBaby) {
			head.xScale = head.yScale = head.zScale = 1.3F;
		}
		look(head, state);
		float spread = spread(state);
		float beat = Mth.cos(state.ageInTicks * 1.1F);
		crest.xRot = CREST_DOWN * (1 - (state instanceof PetRenderState pet ? pet.crest : 0));
		body.xRot = Mth.lerp(spread, STANDS, FLIES);
		tail.xRot = Mth.lerp(spread, tail.xRot, 0.1F);
		leftWing.zRot -= spread * (1.45F + beat * 0.7F);
		rightWing.zRot += spread * (1.45F + beat * 0.7F);
		float lift = spread * beat * 0.5F;
		body.y += lift + spread * 0.6F;
		head.y += lift + spread;
		head.z -= 0.6F * spread;
		for (ModelPart leg : new ModelPart[] {leftLeg, rightLeg}) {
			leg.y -= 1.2F * spread;
			leg.xRot += 0.9F * spread;
		}
		float step = Mth.cos(state.walkAnimationPos * 1.2F) * state.walkAnimationSpeed * (1 - spread);
		leftLeg.xRot += step;
		rightLeg.xRot -= step;
		// A quick tilt of the head now and then.
		float curious = Mth.sin(state.ageInTicks * 0.06F + state.phase);
		head.zRot += (curious > 0.75F ? 0.35F : curious < -0.85F ? -0.35F : 0) * (1 - spread) * (1 - state.rest);
		head.xRot += 0.5F * state.bite;
		float settled = isOnShoulder(state) ? 0 : state.rest * (1 - spread);
		body.y += 1.4F * settled;
		head.y += 1.9F * settled;
		// Asleep with its beak in its back.
		if (state instanceof PetRenderState pet && pet.lying) {
			head.yRot += 2.4F * settled;
		}
	}
}
