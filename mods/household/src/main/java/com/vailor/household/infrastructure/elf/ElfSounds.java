package com.vailor.household.infrastructure.elf;

import com.vailor.household.HouseholdMod;
import com.vailor.household.domain.elf.Voice;
import java.util.Locale;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Every noise of every voice. */
public final class ElfSounds {
	private static final SoundEvent[][] ALL = new SoundEvent[Voice.values().length][Voice.Noise.values().length];

	static {
		for (Voice voice : Voice.values()) {
			for (Voice.Noise noise : Voice.Noise.values()) {
				Identifier id = HouseholdMod.id(("entity.elf." + voice + "." + noise).toLowerCase(Locale.ROOT));
				ALL[voice.ordinal()][noise.ordinal()] = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
			}
		}
	}

	private ElfSounds() {
	}

	/** Before the registries close. */
	public static void register() {
	}

	public static SoundEvent of(Voice voice, Voice.Noise noise) {
		return ALL[voice.ordinal()][noise.ordinal()];
	}
}
