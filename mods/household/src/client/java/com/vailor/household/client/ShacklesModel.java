package com.vailor.household.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A cuff round each ankle, on the bones of the elf, and a chain of five links from one to the other. The links never
 * change their length. From each cuff two go straight down as far as the ground, and what is left over lies on it.
 * Only at a long step does the chain leave the ground, and at the longest it is nearly straight.
 */
final class ShacklesModel extends ElfModel {
	private static final int LINKS = 5;
	private static final float LINK = 1.25F;
	private static final float GROUND = 23.55F;
	/** The cushion it sleeps on is a pixel high. */
	private static final float CUSHION = GROUND - 1;

	private final ModelPart[] links = new ModelPart[LINKS];

	ShacklesModel(ModelPart root) {
		super(root);
		for (int i = 0; i < LINKS; i++) {
			links[i] = root.getChild("link_" + i);
		}
	}

	static LayerDefinition createLayer() {
		CubeListBuilder none = CubeListBuilder.create();
		CubeDeformation around = new CubeDeformation(0.4F, 0, 0.4F);
		return bones(none, none, none, none, none, none,
				CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 3, -0.5F, 1, 1, 1, around),
				CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-0.5F, 3, -0.5F, 1, 1, 1, around)).apply(ShacklesModel::withLinks);
	}

	private static MeshDefinition withLinks(MeshDefinition mesh) {
		// Wide one way and thin the other, and each a quarter turn from the one before.
		CubeDeformation flat = new CubeDeformation(-0.05F, -0.2F, -0.3F);
		for (int i = 0; i < LINKS; i++) {
			mesh.getRoot().addOrReplaceChild("link_" + i, CubeListBuilder.create().texOffs(i % 2 == 0 ? 8 : 14, 0).addBox(-0.5F, -1, -0.5F, 1, 2, 1, flat), PartPose.ZERO);
		}
		return mesh;
	}

	@Override
	public void setupAnim(ElfRenderState state) {
		super.setupAnim(state);
		// With its legs flat on the ground it hangs between them, else before them.
		boolean down = state.asleep || state.sitting;
		float inside = down ? 0.95F : 0.35F, ahead = down ? 0 : -0.95F;
		hang(ring(rightLeg, inside, ahead), ring(leftLeg, -inside, ahead), state.asleep ? CUSHION : GROUND);
	}

	/** Where the chain is fixed to a cuff. */
	private static Vector3f ring(ModelPart leg, float inside, float ahead) {
		return new Quaternionf().rotationZYX(leg.zRot, leg.yRot, leg.xRot).transform(new Vector3f(inside, ANKLES, ahead)).add(leg.x, leg.y, leg.z);
	}

	/** Both halves are alike. All is counted in links: how far along each of the first two goes, how far down, and how far ahead. */
	private void hang(Vector3f from, Vector3f to, float floor) {
		Vector3f along = new Vector3f(to).sub(from);
		float reach = (along.length() - LINK) / 2 / LINK, height = Math.clamp((floor - (from.y + to.y) / 2) / LINK, 0.01F, 2);
		along.normalize();
		Vector3f ahead = new Vector3f(0, 1, 0).cross(along).normalize();
		float steep = Math.min(1, height), rest = height - steep;
		float first = flat(steep), second = flat(rest);
		Vector3f one, two;
		if (reach <= first + second) {
			float way = Math.clamp(reach / Math.max(0.01F, first + second), -1, 1), aside = flat(way);
			one = new Vector3f(first * way, steep, first * aside);
			two = new Vector3f(second * way, rest, second * aside);
		} else {
			// Both hang freely, the second half as steep, if that keeps them off the ground; else they just touch it.
			double bend = Math.acos(Math.min(1, (Math.sqrt(9 + 8 * reach) - 1) / 4)), steepness = 2 * bend, slope = bend;
			if (Math.sin(steepness) + Math.sin(slope) > height) {
				double straight = Math.atan2(height, reach), elbow = Math.acos(Math.min(1, Math.hypot(height, reach) / 2));
				steepness = straight + elbow;
				slope = straight - elbow;
			}
			one = new Vector3f((float) Math.cos(steepness), (float) Math.sin(steepness), 0);
			two = new Vector3f((float) Math.cos(slope), (float) Math.sin(slope), 0);
		}
		Vector3f at = new Vector3f(from);
		at = lay(0, at, turned(one, along, ahead, 1));
		at = lay(1, at, turned(two, along, ahead, 1));
		at = lay(2, at, along);
		at = lay(3, at, turned(two, along, ahead, -1));
		lay(4, at, turned(one, along, ahead, -1));
	}

	private static float flat(float steep) {
		return (float) Math.sqrt(Math.max(0, 1 - steep * steep));
	}

	/** @param half 1 on the way out, -1 on the way back up */
	private static Vector3f turned(Vector3f way, Vector3f along, Vector3f ahead, int half) {
		return new Vector3f(along).mul(way.x).add(0, way.y * half, 0).add(new Vector3f(ahead).mul(way.z * half));
	}

	/** @return where the next one begins */
	private Vector3f lay(int which, Vector3f at, Vector3f way) {
		Vector3f next = new Vector3f(way).mul(LINK).add(at), y = new Vector3f(way).normalize();
		Vector3f x = Math.abs(y.y) > 0.97F ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
		x.cross(y).normalize();
		if (which % 2 == 0) {
			x.cross(y);
		}
		Vector3f turns = new Matrix3f(x, y, new Vector3f(x).cross(y)).getNormalizedRotation(new Quaternionf()).getEulerAnglesZYX(new Vector3f());
		ModelPart link = links[which];
		link.setPos((at.x + next.x) / 2, (at.y + next.y) / 2, (at.z + next.z) / 2);
		link.setRotation(turns.x, turns.y, turns.z);
		return next;
	}
}
