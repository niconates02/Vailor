package com.vailor.wilds.client.sandstorm;

import com.vailor.wilds.dryland.infrastructure.Sandstorms;
import com.vailor.wilds.plants.domain.Wind;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * What one player sees and hears of a sandstorm where they stand: nothing outside the dry lands, and only the wind
 * under a roof. The surroundings are looked at a few times a second, a handful of columns each time.
 */
public final class SandstormView {
	private static final int LOOK_EVERY = 5;
	private static final int STEP = 3;
	private static final float CATCHES_UP = 0.05F;
	private static final int GRAINS = 30;
	private static final int WISPS = 5;
	private static final int REACH = 14;
	private static final int TICKS_PER_DAY = 24_000;

	private static float dry;
	private static float open;
	private static float red;
	private static float light;
	private static float strength;
	private static float redness;
	private static float loudness;
	private static WindSound sound;

	private SandstormView() {
	}

	public static void register() {
		ParticleProviderRegistry.getInstance().register(Sandstorms.GRAIN, SandParticle.Grain::new);
		ParticleProviderRegistry.getInstance().register(Sandstorms.WISP, SandParticle.Wisp::new);
		ClientTickEvents.END_LEVEL_TICK.register(SandstormView::tick);
	}

	/** From 0 to 1: how thick the sand is around the eyes of the player. */
	public static float strength() {
		return strength;
	}

	/** From 0 in the desert to 1 in the badlands, where the sand is red. */
	public static float redness() {
		return redness;
	}

	static float loudness() {
		return loudness;
	}

	private static void tick(ClientLevel level) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		float blows = Sandstorms.strengthIn(level);
		if (blows == 0 && strength == 0 && loudness == 0) {
			return;
		}
		Vec3 eye = client.gameRenderer.mainCamera().position();
		if (level.getGameTime() % LOOK_EVERY == 0) {
			lookAround(level, BlockPos.containing(eye));
		}
		strength = towards(strength, blows * dry * open);
		redness = towards(redness, red);
		float audible = blows == 0 ? 0 : 0.15F + 0.85F * blows;
		loudness = towards(loudness, audible * dry * light * (0.35F + 0.65F * open));
		if (loudness > 0 && (sound == null || sound.isStopped())) {
			sound = new WindSound();
			client.getSoundManager().play(sound);
		}
		blow(level, eye, blows * dry * Math.max(open, light * 0.5F));
	}

	private static float towards(float now, float wanted) {
		return Math.abs(wanted - now) < 0.004F ? wanted : Mth.lerp(CATCHES_UP, now, wanted);
	}

	/** Leaves are no roof, and one block overhead is not a house: it is the share of open columns that counts. */
	private static void lookAround(ClientLevel level, BlockPos eye) {
		var biome = level.getBiome(eye);
		dry = biome.is(Sandstorms.BIOMES) ? 1 : 0;
		red = biome.is(Biomes.DESERT) ? 0 : 1;
		light = Math.clamp(level.getBrightness(LightLayer.SKY, eye) / 8F, 0, 1);
		int columns = 0;
		for (int dx = -STEP; dx <= STEP; dx += STEP) {
			for (int dz = -STEP; dz <= STEP; dz += STEP) {
				columns += isOpen(level, eye.offset(dx, 0, dz)) ? 1 : 0;
			}
		}
		boolean roofed = !isOpen(level, eye);
		open = Math.clamp((columns / 9F - (roofed ? 0.6F : 0.2F)) / 0.4F, 0, 1);
	}

	private static boolean isOpen(ClientLevel level, BlockPos pos) {
		return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) <= pos.getY() + 1;
	}

	/** Grains and wisps come in from the windward side. They fly in the open only. */
	private static void blow(ClientLevel level, Vec3 eye, float amount) {
		if (amount <= 0) {
			return;
		}
		RandomSource random = level.getRandom();
		Wind wind = Wind.onDay(level.getGameTime() / TICKS_PER_DAY);
		int grains = Mth.floor(GRAINS * amount + random.nextFloat());
		int wisps = Mth.floor(WISPS * amount * amount + random.nextFloat() * 0.9F);
		for (int i = 0; i < grains + wisps; i++) {
			double x = eye.x - wind.x() * 5 + (random.nextDouble() * 2 - 1) * REACH;
			double z = eye.z - wind.z() * 5 + (random.nextDouble() * 2 - 1) * REACH;
			double y = eye.y - 2.5 + random.nextDouble() * 9 * random.nextDouble();
			BlockPos pos = BlockPos.containing(x, y, z);
			if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY() || level.getBlockState(pos).is(BlockTags.LEAVES)) {
				continue;
			}
			ParticleOptions kind = i < grains ? Sandstorms.GRAIN : Sandstorms.WISP;
			double speed = (0.2 + 0.4 * amount) * (0.8 + 0.4 * random.nextDouble());
			level.addParticle(kind, x, y, z, wind.x() * speed, (random.nextDouble() - 0.55) * 0.05, wind.z() * speed);
		}
	}
}
