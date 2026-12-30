package com.vailor.stonewake.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.stonewake.infrastructure.swamp.SwampGolem;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityAttachment;

final class SwampGolemRenderer extends GolemRenderer<SwampGolem, IronGolemRenderState, SwampGolemModel> {
	private static final String NAME = "swamp_golem";
	private static final float RISES = 40;
	private static final float STRIDE = 13;
	private static final float SWAY = 6.5F;
	private static final float HARDLY_MOVES = 0.01F;

	private final Easing sunk = new Easing();
	/** Of those on the move: whether they go down. */
	private final Map<SwampGolem, Boolean> sinks = new WeakHashMap<>();

	SwampGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new SwampGolemModel(context.bakeLayer(SwampGolemModel.LAYER)), 0.7F, NAME);
		addLayer(new Glow<>(this, NAME));
	}

	@Override
	public IronGolemRenderState createRenderState() {
		return new SwampGolemRenderState();
	}

	@Override
	public void extractRenderState(SwampGolem golem, IronGolemRenderState state, float partialTicks) {
		super.extractRenderState(golem, state, partialTicks);
		state.attackTicksRemaining = Math.max(0, golem.swingTicks() - partialTicks);
		boolean down = golem.isLurking();
		if (golem.isRising()) {
			// The server says only that it moves: so away from how it was. One never seen before is coming up.
			down = sinks.computeIfAbsent(golem, mover -> sunk.last(mover, 1) < 0.5F);
		} else {
			sinks.remove(golem);
		}
		float first = golem.isLurking() || golem.isRising() ? 1 : 0;
		((SwampGolemRenderState) state).sunk = Mth.smoothstep(sunk.move(golem, down ? 1 : 0, first, RISES, state.ageInTicks));
		if (state.nameTagAttachment != null) {
			// Asked anew each time: the game keeps the one in the state from frame to frame, and the box changes.
			state.nameTagAttachment = golem.getAttachments().get(EntityAttachment.NAME_TAG, 0, golem.getYRot(partialTicks));
		}
	}

	/** It sways from foot to foot as an iron golem does. */
	@Override
	protected void setupRotations(IronGolemRenderState state, PoseStack pose, float bodyRot, float scale) {
		super.setupRotations(state, pose, bodyRot, scale);
		if (state.walkAnimationSpeed >= HARDLY_MOVES) {
			pose.rotateDegrees(Axis.ZP, SWAY * Mth.triangleWave(state.walkAnimationPos + STRIDE / 2, STRIDE));
		}
	}
}
