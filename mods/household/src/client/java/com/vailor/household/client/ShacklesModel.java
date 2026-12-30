package com.vailor.household.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A cuff round each ankle, on the bones of the elf, and between its legs a chain of three links from the inner side of one to the
 * inner side of the other. It sags to the ground while the feet are close, and is pulled straight at a long step.
 */
final class ShacklesModel extends ElfModel {
	private static final int LINKS = 3;
	private static final float LINK = 1.1F;
	/** How long one is modelled, from where it takes hold of the one before to where the next one does. */
	private static final float MODELLED = 1.25F;
	private static final float GROUND = 23.55F;
	/** The cushion it sleeps on is a pixel high. */
	private static final float CUSHION = GROUND - 1;

	/** Just within the cuff. */
	private static final float INSIDE = 0.8F;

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
		hang(ring(rightLeg, INSIDE), ring(leftLeg, -INSIDE), state.asleep ? CUSHION : GROUND);
	}

	/** Where the chain is fixed to a cuff. */
	private static Vector3f ring(ModelPart leg, float inside) {
		return new Quaternionf().rotationZYX(leg.zRot, leg.yRot, leg.xRot).transform(new Vector3f(inside, ANKLES + 0.2F, 0)).add(leg.x, leg.y, leg.z);
	}

	/** The first goes down, the second across and the third up again. Closer or farther than they reach, they give a little. */
	private void hang(Vector3f from, Vector3f to, float floor) {
		Vector3f along = new Vector3f(to).sub(from);
		float apart = Math.max(0.01F, along.length());
		along.div(apart);
		float middle = Math.min(LINK, apart), side = (apart - middle) / 2;
		float sag = 0;
		if (side < LINK) {
			sag = Math.min(Mth.sqrt(LINK * LINK - side * side), Math.max(0, floor - (from.y + to.y) / 2));
		} else {
			middle = side = apart / LINKS;
		}
		Vector3f at = lay(0, new Vector3f(from), new Vector3f(along).mul(side).add(0, sag, 0));
		at = lay(1, at, new Vector3f(along).mul(middle));
		lay(2, at, new Vector3f(along).mul(side).add(0, -sag, 0));
	}

	/** @return where the next one begins */
	private Vector3f lay(int which, Vector3f at, Vector3f way) {
		Vector3f next = new Vector3f(way).add(at), y = new Vector3f(way).normalize();
		Vector3f x = Math.abs(y.y) > 0.97F ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
		x.cross(y).normalize();
		if (which % 2 == 0) {
			x.cross(y);
		}
		Vector3f turns = new Matrix3f(x, y, new Vector3f(x).cross(y)).getNormalizedRotation(new Quaternionf()).getEulerAnglesZYX(new Vector3f());
		ModelPart link = links[which];
		link.setPos((at.x + next.x) / 2, (at.y + next.y) / 2, (at.z + next.z) / 2);
		link.yScale = way.length() / MODELLED;
		link.setRotation(turns.x, turns.y, turns.z);
		return next;
	}
}
