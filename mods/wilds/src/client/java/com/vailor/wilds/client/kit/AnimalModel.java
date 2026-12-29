package com.vailor.wilds.client.kit;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * Base of every animal model. It needs a constructor taking the root part, and a static
 * {@code LayerDefinition createLayer()} for the adult; the young use the same shape, scaled.
 */
public abstract class AnimalModel extends EntityModel<AnimalRenderState> {
	private final @Nullable ModelPart moodyHead;
	private final @Nullable ModelPart moodyTail;

	protected AnimalModel(ModelPart root) {
		super(root);
		Function<String, @Nullable ModelPart> parts = root.createPartLookup();
		moodyHead = parts.apply("head");
		moodyTail = parts.apply("tail");
	}

	/** Call this first in your own; it puts every part back. The mood of a pet shows in the parts named head and tail. */
	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		if (moodyTail != null) {
			moodyTail.yRot += Mth.sin(state.ageInTicks * 0.9F) * 0.45F * state.cheer * (1 - state.rest * 0.6F);
			moodyTail.xRot -= state.down ? 0.35F : 0;
		}
		if (moodyHead != null && state.down) {
			moodyHead.xRot += 0.4F;
		}
	}

	/** Turns the head towards what the animal looks at, on top of the head's own pose. */
	protected static void look(ModelPart head, AnimalRenderState state) {
		head.xRot += state.xRot * Mth.DEG_TO_RAD;
		head.yRot += state.yRot * Mth.DEG_TO_RAD;
	}

	/** Moves to the hand or mouth that carries things. Only for animals drawn by a renderer that shows them. */
	public void toHand(PoseStack pose) {
	}

	/** An ordinary four-legged walk. {@code reach} of 1.2 suits long legs, less suits short ones. */
	protected static void walk(AnimalRenderState state, float reach, ModelPart leftFront, ModelPart rightFront,
			ModelPart leftHind, ModelPart rightHind) {
		float swing = Mth.cos(state.walkAnimationPos * 0.6662F) * reach * state.walkAnimationSpeed;
		leftFront.xRot += swing;
		rightHind.xRot += swing;
		rightFront.xRot -= swing;
		leftHind.xRot -= swing;
	}

	/** A wave running down a tail or a fish, from the first segment to the last. */
	protected static void sway(AnimalRenderState state, float speed, float width, ModelPart... segments) {
		for (int i = 0; i < segments.length; i++) {
			segments[i].yRot += Mth.sin(state.ageInTicks * speed - i * 0.9F) * width;
		}
	}
}
