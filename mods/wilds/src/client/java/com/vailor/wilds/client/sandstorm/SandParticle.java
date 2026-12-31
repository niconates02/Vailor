package com.vailor.wilds.client.sandstorm;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** A grain of sand or a wisp of dust, carried along by the wind and gone when it meets something. */
final class SandParticle extends SingleQuadParticle {
	private static final int FADES = 8;
	private final boolean wisp;
	private final float thickness;
	private final double sway;

	private SandParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za,
			TextureAtlasSprite sprite, boolean wisp, RandomSource random) {
		super(level, x, y, z, sprite);
		this.wisp = wisp;
		xd = xa;
		yd = ya;
		zd = za;
		friction = 1;
		gravity = 0;
		sway = random.nextDouble() * Math.PI * 2;
		lifetime = 26 + random.nextInt(16);
		quadSize = wisp ? 0.7F + random.nextFloat() * 0.6F : 0.1F + random.nextFloat() * 0.06F;
		thickness = wisp ? 0.55F : 1;
		setSize(0.05F, 0.05F);
		float red = SandstormView.redness();
		setColor(Mth.lerp(red, 1, 0.92F), Mth.lerp(red, 1, 0.62F), Mth.lerp(red, 1, 0.42F));
		setAlpha(wisp ? 0 : 1);
	}

	@Override
	public void tick() {
		super.tick();
		yd += Math.sin(age * 0.35 + sway) * 0.004;
		if (wisp) {
			setAlpha(thickness * Math.clamp(Math.min(age, lifetime - age) / (float) FADES, 0, 1));
		}
		if (age > 1 && Math.abs(xd) + Math.abs(zd) < 0.02) {
			remove();
		}
	}

	@Override
	protected Layer getLayer() {
		return wisp ? Layer.TRANSLUCENT : Layer.OPAQUE;
	}

	record Grain(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
				double xa, double ya, double za, RandomSource random) {
			return new SandParticle(level, x, y, z, xa, ya, za, sprites.get(random), false, random);
		}
	}

	record Wisp(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
				double xa, double ya, double za, RandomSource random) {
			return new SandParticle(level, x, y, z, xa, ya, za, sprites.get(random), true, random);
		}
	}
}
