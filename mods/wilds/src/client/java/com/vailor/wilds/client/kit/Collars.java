package com.vailor.wilds.client.kit;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import org.jspecify.annotations.Nullable;

/** Where each kind of pet wears its collar. A band round one part of its model, so the model itself need not know. */
public final class Collars {
	/**
	 * @param path the part that carries it, from the root down, such as {@code body/neck}
	 * @param band the collar, in the space of that part
	 */
	public record Collar(String path, ModelPart band) {
		/** The parts from the root down to the one that carries it. */
		public ModelPart[] carriers(ModelPart root) {
			String[] names = path.split("/");
			ModelPart[] parts = new ModelPart[names.length + 1];
			parts[0] = root;
			for (int i = 0; i < names.length; i++) {
				parts[i + 1] = parts[i].getChild(names[i]);
			}
			return parts;
		}
	}

	private static final float LOOSE = 0.3F;
	private static final Map<String, Collar> BY_ANIMAL = new HashMap<>();

	private Collars() {
	}

	/**
	 * @param animal the path of its entity id
	 * @param x      the box that the collar goes round, given like {@code addBox}
	 */
	public static void fit(String animal, String path, float x, float y, float z, float width, float height, float depth) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("band", CubeListBuilder.create().texOffs(0, 0)
				.addBox(x, y, z, width, height, depth, new CubeDeformation(LOOSE)), PartPose.ZERO);
		BY_ANIMAL.put(animal, new Collar(path, LayerDefinition.create(mesh, 64, 64).bakeRoot()));
	}

	public static @Nullable Collar of(String animal) {
		return BY_ANIMAL.get(animal);
	}
}
