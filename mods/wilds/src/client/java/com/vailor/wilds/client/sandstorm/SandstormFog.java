package com.vailor.wilds.client.sandstorm;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

/** Lays the storm over the fog, sky and clouds of the place, after everything the game itself puts there. */
public final class SandstormFog {
	/** How far one sees in a full storm. */
	private static final float VIEW = 36;
	private static final float CLEAR = 3;
	private static final Vector3fc SAND = new Vector3f(0.80F, 0.69F, 0.48F);
	private static final Vector3fc RED_SAND = new Vector3f(0.74F, 0.46F, 0.28F);
	private static final float NIGHT = 0.05F;

	private SandstormFog() {
	}

	public static void addTo(EnvironmentAttributeSystem.Builder layers) {
		shorten(layers, EnvironmentAttributes.FOG_START_DISTANCE, CLEAR);
		shorten(layers, EnvironmentAttributes.FOG_END_DISTANCE, VIEW);
		shorten(layers, EnvironmentAttributes.SKY_FOG_END_DISTANCE, VIEW);
		shorten(layers, EnvironmentAttributes.CLOUD_FOG_END_DISTANCE, VIEW);
		layers.addTimeBasedLayer(EnvironmentAttributes.FOG_COLOR, (color, tick) -> sandy(color));
		layers.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (color, tick) -> sandy(color));
		layers.addTimeBasedLayer(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, (color, tick) -> SandstormView.strength() == 0 ? color
				: new Vector4f(color.x(), color.y(), color.z(), color.w() * (1 - SandstormView.strength())));
	}

	/** Blends how dense the air is, not how far one sees: from a thousand blocks to forty, halfway is eighty. */
	private static void shorten(EnvironmentAttributeSystem.Builder layers, EnvironmentAttribute<Float> distance, float full) {
		layers.addTimeBasedLayer(distance, (now, tick) -> {
			float strength = SandstormView.strength();
			// A start below zero already means haze right at the eye.
			return strength == 0 || now <= full ? now : 1 / Mth.lerp(strength, 1 / now, 1 / full);
		});
	}

	/** Sand by day, and as dark as the sky was by night. */
	private static Vector3fc sandy(Vector3fc color) {
		float strength = SandstormView.strength();
		if (strength == 0) {
			return color;
		}
		float day = Math.clamp(Math.max(color.x(), Math.max(color.y(), color.z())), NIGHT, 1);
		Vector3f sand = new Vector3f(SAND).lerp(RED_SAND, SandstormView.redness()).mul(day);
		return ARGB.srgbLerp(Math.min(1, strength * 1.15F), color, sand);
	}
}
