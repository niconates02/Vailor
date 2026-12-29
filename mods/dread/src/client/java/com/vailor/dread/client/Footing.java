package com.vailor.dread.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;

/** Keeps a model on top of the ground, however far its limbs reach down in a pose. */
final class Footing {
	private static final float PIXELS = 16;
	private static final float GROUND = 24;

	private Footing() {
	}

	/** Call once posed. Raises the body, which must hang straight from the root, by as much as any of it is buried. */
	static void raise(ModelPart body) {
		float[] lowest = {GROUND};
		body.getExtentsForGui(new PoseStack(), corner -> lowest[0] = Math.max(lowest[0], corner.y() * PIXELS));
		body.y -= lowest[0] - GROUND;
	}

	/** Like {@link #raise}, but lowers it as well, so that whatever hangs lowest just touches the ground. */
	static void plant(ModelPart body) {
		float[] lowest = {Float.NEGATIVE_INFINITY};
		body.getExtentsForGui(new PoseStack(), corner -> lowest[0] = Math.max(lowest[0], corner.y() * PIXELS));
		body.y -= lowest[0] - GROUND;
	}
}
