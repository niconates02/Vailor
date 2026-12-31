package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.sounds.SoundEvent;

/** The sounds of one breed. Each needs its entries in sounds.json, with subtitles. */
record Voice(SoundEvent bark, SoundEvent hurt, SoundEvent death) {
	/** Registers them, so call it from a static field. */
	static Voice of(String breed) {
		return new Voice(AnimalType.sound("entity." + breed + ".bark"), AnimalType.sound("entity." + breed + ".hurt"),
				AnimalType.sound("entity." + breed + ".death"));
	}
}
