package com.vailor.dread.client;

import com.vailor.dread.DreadMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A mound of mud under a broad mantle with lily pads on it. The body is a column pushed together
 * like a telescope: to rise it runs out to its full height and tips the mantle back, and the pale
 * ribbed underside faces you. There is no face on it. The two pale drums at the sides are its ears.
 */
final class UndermireModel extends EntityModel<UndermireRenderState> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(DreadMod.id("undermire"), "main");
	private static final int TENDRILS = 5;
	/** A square turned half of a quarter over another one makes a round mound. */
	private static final float TURNED = (float) (Math.PI / 4);
	/** How far the mantle tips back when it stands. */
	private static final float TIPPED = 1.25F;

	private final ModelPart skirt;
	private final ModelPart low;
	private final ModelPart middle;
	private final ModelPart high;
	private final ModelPart mantle;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart[] tendrils = new ModelPart[TENDRILS];
	private final Root leftRoot;
	private final Root rightRoot;

	/** A long arm that passes for a root while it lies still. */
	private record Root(ModelPart upper, ModelPart lower, int side) {
		private static Root of(ModelPart body, String name, int side) {
			ModelPart upper = body.getChild(name);
			return new Root(upper, upper.getChild("lower"), side);
		}

		private void turn(float upperX, float upperZ, float lowerX, float lowerZ) {
			upper.xRot += upperX;
			upper.zRot += side * upperZ;
			lower.xRot += lowerX;
			lower.zRot += side * lowerZ;
		}
	}

	UndermireModel(ModelPart root) {
		super(root);
		skirt = root.getChild("skirt");
		low = skirt.getChild("low");
		middle = low.getChild("middle");
		high = middle.getChild("high");
		mantle = high.getChild("mantle");
		leftEar = mantle.getChild("left_ear");
		rightEar = mantle.getChild("right_ear");
		for (int i = 0; i < TENDRILS; i++) {
			tendrils[i] = mantle.getChild("tendril" + i);
		}
		leftRoot = Root.of(middle, "left_root", 1);
		rightRoot = Root.of(middle, "right_root", -1);
	}

	/** The pose here is the hump. The ground is y = 24, still water comes up to y = 12, and it faces negative z. */
	static LayerDefinition createLayer() {
		var mesh = new MeshDefinition();
		var skirt = mesh.getRoot().addOrReplaceChild("skirt", box(0, 0, -10, -8, -10, 20, 8, 20), at(0, 24, 0, 0, 0, 0));
		skirt.addOrReplaceChild("skirt_turned", box(60, 98, -8.5F, -7, -8.5F, 17, 7, 17), at(0, 0, 0, 0, TURNED, 0));
		var low = skirt.addOrReplaceChild("low", box(0, 54, -8, -10, -7, 16, 10, 14), at(0, -0.5F, 0.5F, 0, 0.12F, 0));
		var middle = low.addOrReplaceChild("middle", box(60, 54, -6.5F, -10, -5.5F, 13, 10, 11), at(0.5F, -0.5F, 0, 0, -0.2F, 0));
		var high = middle.addOrReplaceChild("high", box(0, 78, -5, -10, -4.5F, 10, 10, 9), at(-0.5F, 0, 0, 0, 0.1F, 0));

		var mantle = high.addOrReplaceChild("mantle", box(0, 28, -9, -6, -13, 18, 6, 18), at(0, -7, 4, 0.04F, 0.05F, 0.06F));
		mantle.addOrReplaceChild("mantle_turned", box(0, 98, -7.5F, -5.5F, -7.5F, 15, 5, 15), at(0, 0, -4, 0, TURNED, 0));
		mantle.addOrReplaceChild("hummock", box(80, 0, -4, -3, -4.5F, 8, 4, 9), at(-2, -6, -5, 0.05F, 0.3F, -0.06F));
		mantle.addOrReplaceChild("clod", box(80, 13, -3, -2, -3, 6, 3, 6), at(5, -6, 0, 0, 0.6F, 0.12F));
		mantle.addOrReplaceChild("snag", box(96, 22, -1, -7, -1, 2, 7, 2), at(4, -7, -3, 0.5F, 0.4F, 0.6F));
		mantle.addOrReplaceChild("moss", box(80, 22, -4, -7, 0, 8, 7, 0), at(-4, -8.5F, -4, -0.1F, 0.7F, 0));
		mantle.addOrReplaceChild("moss_across", box(80, 22, -4, -7, 0, 8, 7, 0), at(-4, -8.5F, -4, 0, 2.27F, 0));
		pad(mantle, "pad_front", at(3, -5, -14, 0, 0.4F, 0));
		pad(mantle, "pad_left", at(11.5F, -5.2F, -1, 0, 1.3F, 0.02F));
		pad(mantle, "pad_right", at(-11.5F, -4.6F, 0, 0, -0.5F, -0.03F));
		mantle.addOrReplaceChild("left_ear", box(96, 78, 0, -3, -3, 1, 6, 6), at(8.7F, -3, -9, 0, 0, 0.1F));
		mantle.addOrReplaceChild("right_ear", box(96, 78, -1, -3, -3, 1, 6, 6), at(-8.7F, -3, -9, 0, 0, -0.1F));
		float[][] rim = {{-7, -12.5F}, {-2, -14}, {6, -12.5F}, {9.4F, -5}, {-9.4F, -4}};
		for (int i = 0; i < TENDRILS; i++) {
			mantle.addOrReplaceChild("tendril" + i, box(110, 78, -0.5F, 0, -0.5F, 1, 10, 1), at(rim[i][0], -1, rim[i][1], 0, 0, 0));
		}

		root(middle, "left_root", 1);
		root(middle, "right_root", -1);
		return LayerDefinition.create(mesh, 128, 128);
	}

	private static void pad(PartDefinition mantle, String name, PartPose pose) {
		mantle.addOrReplaceChild(name, box(64, 78, -4, 0, -4, 8, 0, 8), pose);
	}

	private static void root(PartDefinition body, String name, int side) {
		var upper = body.addOrReplaceChild(name, box(40, 78, -1.5F, -1, -1.5F, 3, 14, 3),
				at(side * 5.5F, -6, -1, side * -0.35F, 0, side * -1.6F));
		var lower = upper.addOrReplaceChild("lower", box(52, 78, -1, 0, -1, 2, 14, 2), at(0, 12.5F, 0, -0.3F, 0, side * 0.5F));
		for (int i = 0; i < 3; i++) {
			lower.addOrReplaceChild("finger" + i, box(60, 78, -0.5F, 0, -0.5F, 1, 6, 1), at(0, 13, 0, -0.5F + 0.4F * i, 0, 0.6F * (i - 1)));
		}
	}

	private static CubeListBuilder box(int u, int v, float x, float y, float z, int width, int height, int depth) {
		return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, depth);
	}

	private static PartPose at(float x, float y, float z, float xRot, float yRot, float zRot) {
		return PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot);
	}

	@Override
	public void setupAnim(UndermireRenderState state) {
		super.setupAnim(state);
		breathe(state.ageInTicks, state.alert);
		listen(state.ageInTicks, state.alert * (1 - state.rear));
		swim(state.walkAnimationPos * 0.6F, Math.min(state.walkAnimationSpeed * 1.5F, 1) * (1 - state.rear));
		rear(state.rear, state.ageInTicks);
		fall(state.fall);
	}

	/** Asleep, one slow breath every ten seconds: too little to be sure you saw it. */
	private void breathe(float age, float alert) {
		float breath = Mth.sin(age * Mth.lerp(alert, 0.03F, 0.05F));
		mantle.y -= breath * 0.35F;
		skirt.xScale += breath * 0.012F;
		skirt.zScale += breath * 0.012F;
	}

	/** The drums stand out from the sides and shiver, and the mantle turns a little to and fro. */
	private void listen(float age, float alert) {
		float shiver = 0.06F * Mth.sin(age * 1.7F);
		leftEar.zRot += alert * (0.75F + shiver);
		rightEar.zRot -= alert * (0.75F - shiver);
		mantle.yRot += alert * 0.13F * Mth.sin(age * 0.07F);
		mantle.xRot -= alert * 0.12F;
	}

	/** Low and flat, hauled along by both roots together. */
	private void swim(float stride, float reach) {
		float pull = Mth.sin(stride);
		leftRoot.turn(-pull * 0.7F * reach, 0.1F * reach, 0.4F * reach * Mth.cos(stride), 0);
		rightRoot.turn(-pull * 0.7F * reach, 0.1F * reach, 0.4F * reach * Mth.cos(stride), 0);
		mantle.xRot += 0.1F * reach * Mth.cos(stride);
		mantle.zRot += 0.07F * reach * Mth.sin(stride * 0.5F);
		skirt.zScale += 0.08F * reach * pull;
		for (int i = 0; i < TENDRILS; i++) {
			tendrils[i].xRot += reach * (0.7F + 0.2F * Mth.sin(stride + i));
		}
	}

	private void rear(float rear, float age) {
		float sway = Mth.sin(age * 0.11F) * 0.04F * rear;
		low.y -= 6 * rear;
		middle.y -= 8.5F * rear;
		high.y -= 9 * rear;
		low.xRot += 0.18F * rear;
		middle.xRot -= 0.12F * rear;
		high.xRot -= 0.25F * rear;
		low.zRot += sway;
		middle.zRot += sway;
		high.zRot -= 2 * sway;
		mantle.y -= 2 * rear;
		mantle.xRot -= TIPPED * rear;
		skirt.xScale -= 0.1F * rear;
		skirt.zScale -= 0.1F * rear;
		leftRoot.turn(-0.5F * rear, -0.75F * rear, -0.5F * rear, 0.1F * rear);
		rightRoot.turn(-0.9F * rear, -0.45F * rear, -0.7F * rear, 0.2F * rear);
		leftEar.zRot += 0.9F * rear;
		rightEar.zRot -= 0.9F * rear;
		// However the mantle is tipped, what hangs from it hangs down.
		for (int i = 0; i < TENDRILS; i++) {
			tendrils[i].xRot += rear * (TIPPED + 0.15F + 0.1F * Mth.sin(age * 0.15F + i));
		}
	}

	/** The whole column goes over at the base, and the mantle comes down flat at the far end of it. */
	private void fall(float fall) {
		low.y += 1.5F * fall;
		low.xRot += 1.2F * fall;
		middle.xRot += 0.25F * fall;
		high.xRot += 0.25F * fall;
		mantle.xRot -= 0.2F * fall;
		mantle.z -= 6 * fall;
		leftRoot.turn(0.6F * fall, 0, 0.3F * fall, 0);
		rightRoot.turn(1.0F * fall, 0.1F * fall, 0.4F * fall, 0);
		for (int i = 0; i < TENDRILS; i++) {
			tendrils[i].xRot -= (TIPPED + 0.4F) * fall;
		}
	}
}
