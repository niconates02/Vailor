package com.vailor.stonewake.client;

import com.vailor.stonewake.infrastructure.obsidian.ObsidianGolem;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;

final class ObsidianGolemRenderer extends GolemRenderer<ObsidianGolem, ObsidianGolemRenderState, ObsidianGolemModel> {
	private static final String NAME = "obsidian_golem";
	private static final float SWING_TICKS = 10;
	/** Its arm needs longer to come back than the server counts. The next blow comes after 30. */
	private static final float BLOW_TICKS = 24;
	private static final float BRACES = 4;
	private static final float THANKS = 24;
	private static final float SPEEDS_UP = 8;
	/** In blocks a tick. It walks at less, and keeps up with somebody who sprints at more. */
	private static final double RUNS_FROM = 0.255;
	/** On average so many ticks from one tear to the next. */
	private static final int TEAR_EVERY = 200;

	private final Easing resting = new Easing();
	private final Easing running = new Easing();
	private final Easing covering = new Easing();
	private final Map<ObsidianGolem, Memory> memories = new WeakHashMap<>();

	/** What it takes to see that something has just begun. */
	private static final class Memory {
		private float health;
		private int tick;
		private float struck = Float.NEGATIVE_INFINITY;
		private float mended = Float.NEGATIVE_INFINITY;
	}

	ObsidianGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new ObsidianGolemModel(context.bakeLayer(ObsidianGolemModel.LAYER)), 0.6F, NAME);
		addLayer(new Glow<>(this, NAME));
	}

	@Override
	public ObsidianGolemRenderState createRenderState() {
		return new ObsidianGolemRenderState();
	}

	@Override
	public void extractRenderState(ObsidianGolem golem, ObsidianGolemRenderState state, float partialTicks) {
		super.extractRenderState(golem, state, partialTicks);
		float age = state.ageInTicks;
		state.resting = resting.towards(golem, golem.isResting(), SETTLES, age);
		state.covering = covering.towards(golem, golem.isCovering(), BRACES, age);
		state.running = running.towards(golem, Math.hypot(golem.getX() - golem.xo, golem.getZ() - golem.zo) > RUNS_FROM, SPEEDS_UP, age);

		Memory memory = memories.computeIfAbsent(golem, one -> {
			Memory fresh = new Memory();
			fresh.health = one.getHealth();
			fresh.tick = one.tickCount;
			return fresh;
		});
		if (golem.isSwinging()) {
			memory.struck = age - (SWING_TICKS - golem.swingTicks() + partialTicks);
		}
		if (golem.getHealth() > memory.health) {
			memory.mended = age;
		}
		memory.health = golem.getHealth();
		state.blow = along(age - memory.struck, BLOW_TICKS);
		state.mending = along(age - memory.mended, THANKS);

		if (golem.tickCount != memory.tick) {
			memory.tick = golem.tickCount;
			// The one in a page of the guide is in no world.
			if (!state.isInvisible && golem.level().getEntity(golem.getId()) == golem && golem.getRandom().nextInt(TEAR_EVERY) == 0) {
				weep(golem, state);
			}
		}
	}

	/** From 0 to 1 while it lasts, and 0 again after it. */
	private static float along(float since, float ticks) {
		return since > 0 && since < ticks ? since / ticks : 0;
	}

	/** From the lower end of the tear below its right eye. */
	private static void weep(ObsidianGolem golem, ObsidianGolemRenderState state) {
		float turned = (state.bodyRot + state.yRot * ObsidianGolemModel.LOOKS_ABOUT * (1 - state.resting)) * Mth.DEG_TO_RAD;
		double ahead = 7.4 / 16;
		double aside = 2.0 / 16;
		double up = (22.3 - ObsidianGolemModel.SITS * state.resting) / 16;
		golem.level().addParticle(ParticleTypes.FALLING_OBSIDIAN_TEAR, golem.getX() - Mth.sin(turned) * ahead - Mth.cos(turned) * aside, golem.getY() + up,
				golem.getZ() + Mth.cos(turned) * ahead - Mth.sin(turned) * aside, 0, 0, 0);
	}
}
