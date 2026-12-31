package com.vailor.wilds.client.sandstorm;

import com.vailor.wilds.dryland.infrastructure.Sandstorms;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** The wind of a sandstorm, all around the player, as loud as the storm is where they stand. */
final class WindSound extends AbstractTickableSoundInstance {
	WindSound() {
		super(Sandstorms.WIND, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
		looping = true;
		delay = 0;
		relative = true;
		volume = Math.max(0.01F, SandstormView.loudness());
	}

	@Override
	public void tick() {
		float loudness = SandstormView.loudness();
		if (loudness <= 0) {
			stop();
			return;
		}
		volume = loudness;
		pitch = 0.85F + 0.15F * loudness;
	}
}
