package com.vailor.machina.client;

import com.vailor.machina.domain.gremlin.GremlinKind;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shapes of all looks: the same bones for everyone, with other ears and other things on the head. {@code art/gremlins.py} paints them. */
final class GremlinShapes {
	private GremlinShapes() {
	}

	/** In each family every other one has a hammer, and the rest a wrench. */
	static LayerDefinition of(GremlinKind kind, int look) {
		boolean hammer = look % 2 == 0;
		return LayerDefinition.create(switch (kind) {
			case MOUNTAIN -> mountain(look, hammer);
			case MESA -> mesa(look, hammer);
			case COLD -> cold(look, hammer);
			case SWAMP -> swamp(look, hammer);
			case PALE -> pale(look, hammer);
			case NETHER -> nether(look, hammer);
			case SOUL -> soul(look, hammer);
		}, 64, 64);
	}

	/** Ears: how far up they point, in radians, and how many pieces they have, each narrower than the one before. */
	private static MeshDefinition bones(float earsUp, int pieces, boolean hammer) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 22).addBox(-4, -8, -2.5F, 8, 8, 5)
				.texOffs(0, 34).addBox(-4, -2, -2.5F, 8, 2, 5, new CubeDeformation(0.35F))
				.texOffs(26, 34).addBox(-3, -0.2F, -2.9F, 6, 4, 0)
				.texOffs(38, 34).addBox(3, -1.2F, -2, 2, 3, 1, new CubeDeformation(0.3F)), PartPose.offset(0, GremlinModel.HIPS, 0));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -6, -6, 10, 6, 7)
				.texOffs(34, 2).addBox(-1, -3, -7, 2, 2, 1), PartPose.offset(0, -8, -1.5F));
		// The lower jaw stands out before the upper one, and its teeth before the lip.
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(0, 13).addBox(-5, 0, -6.5F, 10, 2, 7, new CubeDeformation(0.15F))
				.texOffs(34, 0).addBox(-5, -2, -6.6F, 10, 2, 0), PartPose.offset(0, 0, 0));
		for (int side = -1; side < 2; side += 2) {
			String name = side < 0 ? "right" : "left";
			CubeListBuilder ear = CubeListBuilder.create().mirror(side > 0).texOffs(34, 5).addBox(side < 0 ? -3 : 0, -2, -0.5F, 3, 4, 1);
			if (pieces > 1) {
				ear.texOffs(42, 5).addBox(side < 0 ? -6 : 3, -2, -0.5F, 3, 3, 1);
			}
			if (pieces > 2) {
				ear.texOffs(50, 5).addBox(side < 0 ? -9 : 6, -2, -0.5F, 3, 1, 1);
			}
			head.addOrReplaceChild(name + "_ear", ear, PartPose.offsetAndRotation(5 * side, -3, -1, 0, -0.35F * side, -earsUp * side));
			root.addOrReplaceChild(name + "_leg", CubeListBuilder.create().mirror(side > 0).texOffs(50, 22).addBox(-1.5F, 0, -1.5F, 3, 7, 3),
					PartPose.offset(2.1F * side, GremlinModel.HIPS, 0));
		}
		PartDefinition arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(26, 22).addBox(-2, -1, -1.5F, 3, 9, 3), PartPose.offset(-5, -7, 0));
		body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(38, 22).addBox(-1, -1, -1.5F, 3, 9, 3), PartPose.offset(5, -7, 0));
		CubeListBuilder tool = CubeListBuilder.create().texOffs(44, 34).addBox(-0.5F, -0.5F, -6, 1, 1, 7);
		if (hammer) {
			tool.texOffs(34, 10).addBox(-1.5F, -2.5F, -8, 3, 5, 3);
		} else {
			// A spanner: a bar across, and its two prongs.
			tool.texOffs(46, 10).addBox(-0.5F, -2, -7, 1, 4, 2, new CubeDeformation(0.2F))
					.texOffs(52, 10).addBox(-0.5F, -2, -9, 1, 1, 2, new CubeDeformation(0.2F)).texOffs(52, 10).addBox(-0.5F, 1, -9, 1, 1, 2, new CubeDeformation(0.2F));
		}
		arm.addOrReplaceChild("tool", tool, PartPose.offsetAndRotation(-0.5F, 7, 0, -0.3F, 0, 0));
		return mesh;
	}

	private static PartDefinition head(MeshDefinition mesh) {
		return mesh.getRoot().getChild("body").getChild("head");
	}

	private static PartDefinition body(MeshDefinition mesh) {
		return mesh.getRoot().getChild("body");
	}

	private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
		return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
	}

	private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d, float wider) {
		return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d, new CubeDeformation(wider));
	}

	private static PartPose turned(float x, float y, float z, float xRot, float yRot, float zRot) {
		return PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot);
	}

	/** All bald. A goat's beard, a collar of wool, a scarf, two short tusks. */
	private static MeshDefinition mountain(int look, boolean hammer) {
		MeshDefinition mesh = bones(new float[] {-0.5F, 0.5F, 0.15F, -0.15F}[look], look == 2 ? 2 : 3, hammer);
		PartDefinition jaw = head(mesh).getChild("jaw");
		switch (look) {
			case 0 -> jaw.addOrReplaceChild("beard", box(0, 50, -2, 0, 0, 4, 6, 0), turned(0, 2, -6.3F, 0.1F, 0, 0));
			case 1 -> body(mesh).addOrReplaceChild("mantle", box(0, 55, -4.5F, -8.4F, -2.5F, 9, 3, 5, 0.6F), PartPose.ZERO);
			case 2 -> body(mesh).addOrReplaceChild("scarf", box(0, 53, -4, -8.6F, -3, 8, 3, 6, 0.4F), PartPose.ZERO);
			default -> jaw.addOrReplaceChild("tusks", box(34, 43, -4.5F, -2, -7.4F, 1, 3, 1).texOffs(34, 43).addBox(3.5F, -2, -7.4F, 1, 3, 1), PartPose.ZERO);
		}
		return mesh;
	}

	/** Prospectors: cloth wound about the head, a bald one, a headband with a topknot, a leather cap. */
	private static MeshDefinition mesa(int look, boolean hammer) {
		MeshDefinition mesh = bones(new float[] {0.05F, -0.15F, 0.4F, 0.2F}[look], 3, hammer);
		PartDefinition head = head(mesh);
		CubeListBuilder goggles = box(34, 43, -3.5F, -7.2F, -7.4F, 3, 3, 1).texOffs(34, 43).addBox(0.5F, -7.2F, -7.4F, 3, 3, 1);
		switch (look) {
			case 0 -> {
				head.addOrReplaceChild("hat", box(0, 41, -5, -7, -6, 10, 3, 7, 0.4F), PartPose.ZERO);
				head.addOrReplaceChild("goggles", goggles, PartPose.ZERO);
				head.addOrReplaceChild("hat_tail", box(34, 47, -2, 0, 0, 4, 6, 0), turned(2, -4, 1.6F, 0.25F, 0, 0.1F));
			}
			case 1 -> {
			}
			case 2 -> {
				head.addOrReplaceChild("band", box(0, 41, -5, -6, -6, 10, 1, 7, 0.3F), PartPose.ZERO);
				head.addOrReplaceChild("topknot", box(0, 50, -1.5F, -4, -1.5F, 3, 4, 3), turned(0, -6, -1, -0.35F, 0, 0));
				head.addOrReplaceChild("hat_tail", box(34, 47, -2, 0, 0, 4, 6, 0), turned(-2, -5.6F, 1.5F, 0.3F, 0, -0.15F));
			}
			default -> {
				head.addOrReplaceChild("hat", box(0, 41, -5, -6, -5.8F, 10, 2, 7, 0.4F).texOffs(44, 41).addBox(-5.9F, -4, -3, 1, 4, 4).texOffs(44, 41).addBox(4.9F, -4, -3, 1, 4, 4), PartPose.ZERO);
				head.addOrReplaceChild("goggles", goggles, PartPose.offset(0, 0.9F, 0));
			}
		}
		if (look != 2) {
			body(mesh).addOrReplaceChild("scarf", look == 1 ? box(30, 54, -4, -8.6F, -3, 8, 2, 6, 0.4F) : box(0, 53, -4, -8.6F, -3, 8, 3, 6, 0.4F), PartPose.ZERO);
		}
		return mesh;
	}

	/** Two tusks, and against the snow: a hood of fur, nothing at all, a fur hat, a hood with antlers. */
	private static MeshDefinition cold(int look, boolean hammer) {
		MeshDefinition mesh = bones(new float[] {-0.35F, 0.1F, -0.5F, -0.2F}[look], 2, hammer);
		PartDefinition head = head(mesh);
		float tusk = look == 1 ? -4 : -3;
		head.getChild("jaw").addOrReplaceChild("tusks", box(34, 43, -4.5F, tusk, -7.4F, 1, 4, 1).texOffs(34, 43).addBox(3.5F, tusk, -7.4F, 1, 4, 1), PartPose.ZERO);
		switch (look) {
			case 1 -> {
			}
			case 2 -> head.addOrReplaceChild("hat", box(0, 41, -5, -8.6F, -6.4F, 10, 4, 8, 0.5F).texOffs(38, 41).addBox(-5, -7, -7.6F, 10, 2, 1, new CubeDeformation(0.3F))
					.texOffs(40, 45).addBox(-6.2F, -4.4F, -3.4F, 1, 5, 4).texOffs(40, 45).addBox(5.2F, -4.4F, -3.4F, 1, 5, 4), PartPose.ZERO);
			default -> head.addOrReplaceChild("hood", box(0, 41, -5, -6, -4.5F, 10, 8, 6, 1), PartPose.ZERO);
		}
		if (look == 3) {
			for (int side = -1; side < 2; side += 2) {
				head.addOrReplaceChild(side < 0 ? "right_antler" : "left_antler", box(40, 43, -0.5F, -6, -0.5F, 1, 6, 1)
						.texOffs(46, 43).addBox(side < 0 ? -3.5F : 0.5F, -4, -0.5F, 3, 1, 1).texOffs(56, 43).addBox(side < 0 ? -3.5F : 2.5F, -6, -0.5F, 1, 2, 1),
						turned(2.6F * side, -6.6F, -1.5F, -0.15F, 0, 0.35F * side));
			}
		}
		body(mesh).addOrReplaceChild("mantle", box(0, 55, -4.5F, -8.4F, -2.5F, 9, 3, 5, 0.6F), PartPose.ZERO);
		return mesh;
	}

	/** Three bald ones, the second with a beard of moss, and one under hanging moss. */
	private static MeshDefinition swamp(int look, boolean hammer) {
		MeshDefinition mesh = bones(new float[] {-0.3F, 0.15F, 0.35F, -0.55F}[look], 3, hammer);
		PartDefinition head = head(mesh);
		if (look == 1) {
			head.getChild("jaw").addOrReplaceChild("beard", box(0, 50, -4, 0, 0, 8, 5, 0), turned(0, 2, -6.3F, 0.1F, 0, 0));
		} else if (look == 3) {
			head.addOrReplaceChild("moss", box(0, 41, -5, -6.6F, -6, 10, 1, 7, 0.5F).texOffs(0, 51).addBox(-5.6F, -5.2F, -4.4F, 0, 5, 6)
					.texOffs(14, 51).addBox(5.6F, -5.2F, -4.4F, 0, 5, 6).texOffs(28, 51).addBox(-5, -5.2F, 1.6F, 10, 6, 0), PartPose.ZERO);
		}
		return mesh;
	}

	/** Large ears that stand up. A beard of pale moss, a head full of it, resin in the skin, or an eyeblossom. */
	private static MeshDefinition pale(int look, boolean hammer) {
		MeshDefinition mesh = bones(new float[] {0.6F, 0.45F, 0.7F, 0.55F}[look], 3, hammer);
		PartDefinition head = head(mesh);
		if (look % 2 == 0) {
			head.getChild("jaw").addOrReplaceChild("beard", box(0, 50, -4, 0, 0, 8, 5, 0), turned(0, 2, -6.3F, 0.1F, 0, 0));
		}
		switch (look) {
			case 1 -> head.addOrReplaceChild("moss", box(0, 41, -5, -6.6F, -5, 10, 1, 6, 0.4F).texOffs(28, 51).addBox(-5, -5.4F, 1.5F, 10, 6, 0), PartPose.ZERO);
			case 2 -> head.addOrReplaceChild("resin", box(0, 41, 1, -7, -4, 3, 1, 3).texOffs(12, 41).addBox(-3.4F, -6.7F, -1.6F, 2, 1, 2), PartPose.ZERO);
			case 3 -> {
				head.addOrReplaceChild("blossom", box(4, 41, -2.5F, -1, -2.5F, 5, 1, 5).texOffs(24, 41).addBox(-1, -1.6F, -1, 2, 1, 2),
						turned(-4.6F, -5.4F, -3.4F, 0.35F, 0.3F, -0.75F));
				head.addOrReplaceChild("leaf", box(34, 43, -1.5F, -3, 0, 3, 3, 0), turned(-3, -5.8F, -1, 0, 0.6F, -0.3F));
			}
			default -> {
			}
		}
		return mesh;
	}

	/** Nothing on the head but what grows there: straight horns, a bull's, a ram's, or a crest of spikes. */
	private static MeshDefinition nether(int look, boolean hammer) {
		MeshDefinition mesh = bones(new float[] {-0.1F, -0.4F, -0.55F, 0.4F}[look], 3, hammer);
		PartDefinition head = head(mesh);
		if (look == 3) {
			for (int i = 0; i < 3; i++) {
				head.addOrReplaceChild("spike" + i, box(8 * i, 41, -1, i - 4, -1, 2, 4 - i, 2), turned(0, -5.8F, -4.5F + 2.4F * i, -0.35F - 0.2F * i, 0, 0));
			}
		}
		for (int side = -1; side < 2; side += 2) {
			CubeListBuilder horn = CubeListBuilder.create().mirror(side > 0);
			PartPose at = switch (look) {
				case 0 -> {
					horn.texOffs(0, 41).addBox(-1, -5, -1, 2, 5, 2).texOffs(8, 41).addBox(side < 0 ? -0.5F : -1.5F, -7.5F, -0.5F, 2, 3, 1);
					yield turned(2.6F * side, -5.8F, -2.5F, 0, 0, 0.35F * side);
				}
				case 1 -> {
					horn.texOffs(0, 41).addBox(side < 0 ? -4 : 0, -1, -1, 4, 2, 2).texOffs(12, 41).addBox(side < 0 ? -5 : 3, -5, -0.5F, 2, 5, 1);
					yield turned(4 * side, -5.8F, -2.5F, 0, 0.15F * side, -0.1F * side);
				}
				case 2 -> {
					horn.texOffs(0, 41).addBox(-1, -1, 0, 2, 2, 5).texOffs(14, 41).addBox(side < 0 ? -1.5F : -0.5F, 0, 4, 2, 5, 2).texOffs(22, 41).addBox(side < 0 ? -2 : 1, 3.5F, 1.5F, 1, 2, 3);
					yield turned(4.6F * side, -5.6F, -4, 0.1F, 0.2F * side, 0);
				}
				default -> {
					horn.texOffs(24, 41).addBox(-0.5F, -2, -0.5F, 1, 2, 1);
					yield turned(3.6F * side, -5.8F, -5, 0.2F, 0, 0.25F * side);
				}
			};
			head.addOrReplaceChild(side < 0 ? "right_horn" : "left_horn", horn, at);
		}
		return mesh;
	}

	/** Bones over their own bones: horns laid back, a bald head, a crest of back bones, half of a skull with one horn. */
	private static MeshDefinition soul(int look, boolean hammer) {
		MeshDefinition mesh = bones(new float[] {-0.25F, 0.1F, 0.35F, -0.4F}[look], 2, hammer);
		PartDefinition head = head(mesh);
		if (look != 1) {
			head.addOrReplaceChild("skull", look == 3 ? box(0, 41, -5, -6, -6, 5, 3, 7, 0.45F) : box(0, 41, -5, -6, -6, 10, 3, 7, 0.45F), PartPose.ZERO);
		}
		if (look == 2) {
			for (int i = 0; i < 3; i++) {
				head.addOrReplaceChild("crest" + i, box(0, 51, -0.5F, -3, -1, 1, 3, 2), turned(0, -6.2F, -4.5F + 2.4F * i, -0.4F, 0, 0));
			}
			head.addOrReplaceChild("fangs", box(8, 51, -5.6F, -3, -6.6F, 1, 5, 1).texOffs(8, 51).addBox(4.6F, -3, -6.6F, 1, 5, 1), PartPose.ZERO);
		} else if (look != 1) {
			for (int side = -1; side < (look == 3 ? 1 : 2); side += 2) {
				head.addOrReplaceChild(side < 0 ? "right_horn" : "left_horn", CubeListBuilder.create().mirror(side > 0)
						.texOffs(0, 51).addBox(-1, -1, 0, 2, 2, 5).texOffs(14, 51).addBox(-0.5F, -3, 4, 1, 3, 1),
						look == 0 ? turned(3.8F * side, -5.2F, -1, 0.35F, 0.35F * side, 0) : turned(3.2F * side, -5.8F, -2.6F, 0.9F, 0.45F * side, 0));
			}
		}
		if (look != 2) {
			body(mesh).addOrReplaceChild("ribs", box(18, 51, -4, -8, -2.5F, 8, 5, 5, 0.3F), PartPose.ZERO);
		}
		if (look > 1) {
			body(mesh).getChild("left_arm").addOrReplaceChild("pad", box(34, 43, -1.2F, -2.2F, -2, 4, 3, 4, 0.2F), PartPose.ZERO);
		} else {
			body(mesh).addOrReplaceChild("lantern", box(44, 51, -1.5F, 0.5F, -1.5F, 3, 4, 3), turned(-3, 0, 3.2F, -0.3F, 0, 0));
		}
		return mesh;
	}
}
