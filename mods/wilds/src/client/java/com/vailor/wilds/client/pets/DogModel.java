package com.vailor.wilds.client.pets;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.pets.dogs.Dog.Act;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * One skeleton for all dogs, on which each breed is built to its own measure, in the proportions of the game's own wolf:
 * a broad chest before narrower hips, the head low before it, and four plain legs. They sit, lie, sniff, dig,
 * point and creep in the same way, reckoned from the length of their legs and back.
 */
public class DogModel extends PetModel {
	/** The box of a part: width, height, depth. */
	private record Box(float w, float h, float d) {
	}

	/**
	 * @param legs   their length
	 * @param leg    their thickness
	 * @param carry  how high the tail is held, in radians
	 * @param drops  whether the ears hang
	 */
	private record Build(float legs, float leg, Box chest, Box hips, Box neck, float lean, Box head, Box muzzle, Box ear,
			boolean drops, Box tail, float carry) {
		float length() {
			return chest.d + hips.d;
		}
	}

	private static final Build SHEEPDOG = new Build(7, 2, new Box(8, 7, 6), new Box(6, 6, 8), new Box(5, 3, 4), 0.6F,
			new Box(6, 6, 4), new Box(3, 3, 3), new Box(2, 2, 1), false, new Box(2, 2, 8), -0.75F);
	private static final Build HOUND = new Build(9, 2, new Box(7, 7, 6), new Box(6, 6, 9), new Box(4, 4, 4), 0.55F,
			new Box(6, 6, 4), new Box(3, 3, 4), new Box(1, 5, 3), true, new Box(2, 2, 8), 0.7F);
	private static final Build TERRIER = new Build(4, 2, new Box(7, 6, 5), new Box(6, 5, 5), new Box(4, 3, 3), 0.5F,
			new Box(6, 5, 4), new Box(3, 2, 3), new Box(2, 2, 1), false, new Box(2, 2, 4), 1.1F);
	private static final Build MOUNTAIN_DOG = new Build(8, 3, new Box(10, 9, 8), new Box(8, 8, 9), new Box(6, 4, 5), 0.7F,
			new Box(8, 7, 5), new Box(4, 3, 4), new Box(1, 4, 3), true, new Box(3, 3, 9), -0.5F);

	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart tongue;
	private final ModelPart pack;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;
	private final float legs;
	private final float length;

	public DogModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		neck = body.getChild("neck");
		head = neck.getChild("head");
		tail = body.getChild("tail");
		tongue = head.getChild("tongue");
		pack = body.getChild("pack");
		leftFront = root.getChild("left_front_leg");
		rightFront = root.getChild("right_front_leg");
		leftHind = root.getChild("left_hind_leg");
		rightHind = root.getChild("right_hind_leg");
		legs = 24 - leftHind.getInitialPose().y();
		length = leftHind.getInitialPose().z() - leftFront.getInitialPose().z();
	}

	public static LayerDefinition createSheepdog() {
		return create(SHEEPDOG);
	}

	public static LayerDefinition createHound() {
		return create(HOUND);
	}

	public static LayerDefinition createTerrier() {
		return create(TERRIER);
	}

	public static LayerDefinition createMountainDog() {
		return create(MOUNTAIN_DOG);
	}

	private static CubeListBuilder box(int u, int v, float x, float y, float z, Box size) {
		return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, size.w, size.h, size.d);
	}

	/** Texture positions match dog() in art/pets.py. The body turns about the hips. */
	private static LayerDefinition create(Build b) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		float top = 24 - b.legs + 1 - b.chest.h;
		float rear = b.length() / 2;
		PartDefinition body = root.addOrReplaceChild("body", box(0, 0, -b.chest.w / 2, 0, -b.length(), b.chest)
				.texOffs(36, 0).addBox(-b.hips.w / 2, b.chest.h - b.hips.h - 0.1F, -b.hips.d - 0.1F, b.hips.w, b.hips.h, b.hips.d), PartPose.offset(0, top, rear));

		PartDefinition neck = body.addOrReplaceChild("neck", box(70, 0, -b.neck.w / 2, 1 - b.neck.h, -b.neck.d / 2, b.neck),
				PartPose.offsetAndRotation(0, b.neck.d / 2 + 1.5F, 1 - b.length(), b.lean, 0, 0));
		PartDefinition head = neck.addOrReplaceChild("head", box(0, 18, -b.head.w / 2, -b.head.h + 1.5F, -b.head.d + 1.5F, b.head)
				.texOffs(28, 18).addBox(-b.muzzle.w / 2, 1.5F - b.muzzle.h, 1.5F - b.head.d - b.muzzle.d, b.muzzle.w, b.muzzle.h, b.muzzle.d),
				PartPose.offsetAndRotation(0, 0.5F - b.neck.h, 0, -b.lean, 0, 0));
		head.addOrReplaceChild("tongue", CubeListBuilder.create().texOffs(100, 18).addBox(-1, 0, -2, 2, 1, 2),
				PartPose.offsetAndRotation(0, 1.2F, 2 - b.head.d - b.muzzle.d, 0.5F, 0, 0));
		for (int side = -1; side <= 1; side += 2) {
			PartPose at = b.drops
					? PartPose.offsetAndRotation(side * (b.head.w / 2 + 0.1F), 2 - b.head.h, 1.5F - b.head.d / 2, 0, 0, -side * 0.12F)
					: PartPose.offset(side * (b.head.w / 2 - b.ear.w / 2), 1.5F - b.head.h, 1.5F - b.head.d / 2);
			CubeListBuilder ear = CubeListBuilder.create().texOffs(48, 18).mirror(side < 0);
			head.addOrReplaceChild(side > 0 ? "left_ear" : "right_ear", b.drops
					? ear.addBox(side > 0 ? 0 : -b.ear.w, 0, -b.ear.d / 2, b.ear.w, b.ear.h, b.ear.d)
					: ear.addBox(-b.ear.w / 2, -b.ear.h, -0.5F, b.ear.w, b.ear.h, b.ear.d), at);
		}
		body.addOrReplaceChild("tail", box(100, 0, -b.tail.w / 2, -b.tail.h / 2, -0.5F, b.tail),
				PartPose.offsetAndRotation(0, b.chest.h - b.hips.h + 1.2F, -0.5F, b.carry, 0, 0));
		PartDefinition pack = body.addOrReplaceChild("pack", CubeListBuilder.create()
				.texOffs(24, 34).addBox(-b.chest.w / 2 - 0.5F, -0.6F, 1 - b.length(), b.chest.w + 1, 1, 5), PartPose.ZERO);
		for (int side = -1; side <= 1; side += 2) {
			pack.addOrReplaceChild(side > 0 ? "left_bag" : "right_bag", CubeListBuilder.create().texOffs(0, 34).mirror(side < 0)
					.addBox(side > 0 ? 0 : -3, 0, 0, 3, 6, 7), PartPose.offset(side * b.chest.w / 2, 0.2F, -b.length()));
		}

		// Half a pixel inside the hips, or the two sides would flicker.
		float out = b.hips.w / 2 - b.leg / 2 - 0.5F;
		for (int side = -1; side <= 1; side += 2) {
			String name = side > 0 ? "left_" : "right_";
			CubeListBuilder leg = CubeListBuilder.create().texOffs(58, 18).mirror(side < 0).addBox(-b.leg / 2, 0, -b.leg / 2, b.leg, b.legs, b.leg);
			root.addOrReplaceChild(name + "front_leg", leg, PartPose.offset(side * out, 24 - b.legs, rear - b.length() + b.leg / 2 + 1));
			root.addOrReplaceChild(name + "hind_leg", leg, PartPose.offset(side * out, 24 - b.legs, rear - b.leg / 2 - 1));
		}
		return LayerDefinition.create(mesh, 128, 128);
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		Map<String, AnimalRenderState> poses = new LinkedHashMap<>();
		PetRenderState lying = new PetRenderState();
		lying.lying = true;
		lying.rest = 1;
		poses.put("lying", lying);
		for (Act act : new Act[] {Act.SNIFF, Act.DIG, Act.POINT, Act.CREEP}) {
			PetRenderState state = new PetRenderState();
			state.act = act;
			poses.put(act.name().toLowerCase(java.util.Locale.ROOT), state);
		}
		PetRenderState happy = new PetRenderState();
		happy.cheer = 1;
		happy.pack = true;
		poses.put("happy, with a pack", happy);
		PetRenderState down = new PetRenderState();
		down.down = true;
		poses.put("hurt", down);
		return poses;
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		PetRenderState pet = state instanceof PetRenderState own ? own : null;
		Act act = pet == null ? Act.NONE : pet.act;
		boolean lying = pet != null && pet.lying;
		pack.visible = pet != null && pet.pack;
		tongue.visible = state.cheer > 0.5F && !lying;
		look(head, state);
		walk(state, 1.1F, leftFront, rightFront, leftHind, rightHind);
		head.xRot += 0.35F * state.bite;
		if (lying) {
			lie(state.rest);
		} else if (state.rest > 0) {
			sit(state.rest);
		} else {
			work(act, state.ageInTicks);
		}
	}

	/** The rump comes down to the ground, and the back tilts by just as much as keeps the shoulders where they were. */
	private void sit(float much) {
		float drop = (legs - 2) * much;
		float tilt = (float) Math.asin(drop / length);
		body.y += drop;
		body.xRot -= tilt;
		neck.xRot += tilt * 0.6F;
		head.xRot += tilt * 0.4F;
		float back = length * (1 - Mth.cos(tilt));
		leftFront.z += back;
		rightFront.z += back;
		for (ModelPart leg : new ModelPart[] {leftHind, rightHind}) {
			leg.y += drop;
			leg.xRot -= 1.5F * much;
		}
		leftHind.yRot -= 0.3F * much;
		rightHind.yRot += 0.3F * much;
		tail.xRot += (tilt - Math.max(0, tail.xRot) * 0.6F) * much;
	}

	/** Rolled up as far as a stiff back allows: feet tucked in, the nose laid along the flank and the tail brought round to it. */
	private void lie(float much) {
		float height = 25 - legs - body.getInitialPose().y();
		body.y += (legs - 1) * much;
		body.x -= 2 * much;
		for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
			leg.y += (legs - 1.2F) * much;
			leg.x -= 2 * much;
		}
		leftFront.xRot = rightFront.xRot = Mth.lerp(much, leftFront.xRot, 1.5F);
		leftHind.xRot = rightHind.xRot = Mth.lerp(much, leftHind.xRot, -1.5F);
		neck.y += (height - 2 - neck.y) * much;
		neck.z += 3.5F * much;
		neck.xRot = Mth.lerp(much, neck.xRot, 1.5F);
		neck.yRot = -1.15F * much;
		head.xRot = Mth.lerp(much, head.xRot, -1.5F);
		head.yRot *= 1 - much;
		head.yRot -= 0.35F * much;
		head.zRot += 0.5F * much;
		tail.y += (height - 2.5F - tail.y) * much;
		tail.xRot = Mth.lerp(much, tail.xRot, 0);
		tail.yRot = Mth.lerp(much, tail.yRot, 2.1F);
	}

	private void work(Act act, float age) {
		switch (act) {
			case NONE -> {
			}
			case SNIFF -> {
				neck.xRot += 1.35F;
				head.xRot -= 0.5F + Mth.sin(age * 0.8F) * 0.08F;
				head.yRot += Mth.sin(age * 0.25F) * 0.3F;
				tail.xRot = 0.7F;
			}
			case DIG -> {
				body.xRot += 0.2F;
				neck.xRot += 1;
				head.xRot -= 0.3F;
				leftFront.xRot = -0.7F + Mth.sin(age * 1.4F) * 0.6F;
				rightFront.xRot = -0.7F - Mth.sin(age * 1.4F) * 0.6F;
				leftFront.y += 1;
				rightFront.y += 1;
				tail.xRot = 1.1F;
				tail.yRot += Mth.sin(age * 1.4F) * 0.2F;
			}
			case POINT -> {
				neck.xRot += 0.5F;
				head.xRot -= 0.5F;
				rightFront.xRot = -1.25F;
				rightFront.y -= 0.5F;
				tail.xRot = 0.05F;
			}
			case CREEP -> {
				float low = legs * 0.25F;
				body.y += low;
				neck.xRot += 0.8F;
				head.xRot -= 0.75F;
				for (ModelPart leg : new ModelPart[] {leftFront, rightFront, leftHind, rightHind}) {
					leg.y += low * 0.5F;
				}
				leftFront.xRot -= 0.55F;
				rightFront.xRot -= 0.55F;
				leftHind.xRot += 0.5F;
				rightHind.xRot += 0.5F;
				tail.xRot = -0.9F;
			}
		}
	}
}
