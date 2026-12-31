package com.vailor.stonewake.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.stonewake.StonewakeMod;
import com.vailor.stonewake.domain.obsidian.Bulk;
import com.vailor.stonewake.domain.obsidian.Look;
import com.vailor.stonewake.domain.obsidian.Regrowth;
import com.vailor.stonewake.infrastructure.obsidian.ObsidianGolem;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Vector3fc;

final class ObsidianGolemRenderer extends GolemRenderer<ObsidianGolem, ObsidianGolemRenderState, ObsidianGolemModel> {
	private static final float SWING_TICKS = 10;
	/** Its arm needs longer to come back than the server counts. The next blow comes after 30. */
	private static final float BLOW_TICKS = 24;
	private static final float BRACES = 4;
	private static final float THANKS = 24;
	private static final float SPEEDS_UP = 8;
	private static final float LIGHTS_UP = 30;
	/** While it heals its cracks brighten and dim again, once in so many ticks. */
	private static final float PULSE = 50;
	/** As much light of its own as the crying obsidian in it gives. */
	private static final int SHINE = 10;
	/** In blocks a tick. Only a small one in a hurry does more. The others are too heavy to run. */
	private static final double RUNS_FROM = 0.255;
	/** On average so many ticks from one tear to the next. */
	private static final int TEAR_EVERY = 200;

	private final Map<Look, ObsidianGolemModel> models = new EnumMap<>(Look.class);
	private final Easing resting = new Easing();
	private final Easing running = new Easing();
	private final Easing covering = new Easing();
	private final Easing healing = new Easing();
	private final Map<ObsidianGolem, Memory> memories = new WeakHashMap<>();

	/** What it takes to see that something has just begun. */
	private static final class Memory {
		private float health;
		private int tick;
		private float struck = Float.NEGATIVE_INFINITY;
		private float mended = Float.NEGATIVE_INFINITY;
	}

	private ObsidianGolemRenderer(EntityRendererProvider.Context context, Bulk bulk, float shadow) {
		super(context, model(context, Look.of(bulk).getFirst()), shadow, "obsidian_golem/" + Look.of(bulk).getFirst().id());
		Look.of(bulk).forEach(look -> models.put(look, model(context, look)));
		addLayer(new Glow<>(this, state -> texture(state.look, "_glow")));
		addLayer(new Glow<>(this, state -> texture(state.look, "_heal"), state -> state.healing));
	}

	static EntityRendererProvider<ObsidianGolem> of(Bulk bulk, float shadow) {
		return context -> new ObsidianGolemRenderer(context, bulk, shadow);
	}

	private static ObsidianGolemModel model(EntityRendererProvider.Context context, Look look) {
		return new ObsidianGolemModel(look, context.bakeLayer(ObsidianGolemModel.layer(look)));
	}

	private static Identifier texture(Look look, String what) {
		return StonewakeMod.id("textures/entity/obsidian_golem/" + look.id() + what + ".png");
	}

	@Override
	public Identifier getTextureLocation(ObsidianGolemRenderState state) {
		return texture(state.look, "");
	}

	@Override
	public void submit(ObsidianGolemRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		model = models.get(state.look);
		super.submit(state, pose, collector, camera);
	}

	@Override
	public ObsidianGolemRenderState createRenderState() {
		return new ObsidianGolemRenderState();
	}

	@Override
	public void extractRenderState(ObsidianGolem golem, ObsidianGolemRenderState state, float partialTicks) {
		super.extractRenderState(golem, state, partialTicks);
		state.look = golem.look();
		float age = state.ageInTicks;
		state.resting = resting.towards(golem, golem.isResting(), SETTLES, age);
		state.covering = covering.towards(golem, golem.isCovering(), BRACES, age);
		state.running = running.towards(golem, Math.hypot(golem.getX() - golem.xo, golem.getZ() - golem.zo) > RUNS_FROM, SPEEDS_UP, age);
		state.healing = healing.towards(golem, golem.isHealing(), LIGHTS_UP, age) * (0.7F + 0.3F * Mth.sin(age * Mth.TWO_PI / PULSE));

		Memory memory = memories.computeIfAbsent(golem, one -> {
			Memory fresh = new Memory();
			fresh.health = one.getHealth();
			fresh.tick = one.tickCount;
			return fresh;
		});
		if (golem.isSwinging()) {
			memory.struck = age - (SWING_TICKS - golem.swingTicks() + partialTicks);
		}
		if (Regrowth.isMore(golem.getHealth() - memory.health, golem.getMaxHealth())) {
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

	@Override
	protected int getBlockLightLevel(ObsidianGolem golem, BlockPos pos) {
		return Math.max(SHINE, super.getBlockLightLevel(golem, pos));
	}

	/** From 0 to 1 while it lasts, and 0 again after it. */
	private static float along(float since, float ticks) {
		return since > 0 && since < ticks ? since / ticks : 0;
	}

	/** From below its right eye. */
	private void weep(ObsidianGolem golem, ObsidianGolemRenderState state) {
		ObsidianGolemModel its = models.get(state.look);
		Vector3fc tear = its.shape().tear();
		float turned = (state.bodyRot + state.yRot * its.looksAbout() * (1 - state.resting)) * Mth.DEG_TO_RAD;
		double ahead = tear.z() / 16;
		double aside = tear.x() / 16;
		double up = (tear.y() - its.shape().sits() * state.resting) / 16;
		golem.level().addParticle(ParticleTypes.FALLING_OBSIDIAN_TEAR, golem.getX() - Mth.sin(turned) * ahead - Mth.cos(turned) * aside, golem.getY() + up,
				golem.getZ() + Mth.cos(turned) * ahead - Mth.sin(turned) * aside, 0, 0, 0);
	}
}
