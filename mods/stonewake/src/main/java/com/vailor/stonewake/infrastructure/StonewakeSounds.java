package com.vailor.stonewake.infrastructure;

import com.vailor.stonewake.StonewakeMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** All made by art/make_sounds.py. */
public final class StonewakeSounds {
	public static final Voice HAY_GOLEM = voice("hay_golem");
	public static final SoundEvent HAY_GOLEM_HARVEST = register("entity.hay_golem.harvest");

	public static final Voice CLAY_GOLEM = voice("clay_golem");
	public static final SoundEvent CLAY_GOLEM_SWING = register("entity.clay_golem.swing");

	public static final Voice MOSSY_GOLEM = voice("mossy_golem");
	public static final SoundEvent MOSSY_GOLEM_HEAL = register("entity.mossy_golem.heal");

	public static final Voice AMETHYST_GOLEM = voice("amethyst_golem");
	public static final SoundEvent AMETHYST_GOLEM_HUM = register("entity.amethyst_golem.hum");
	/** It has found an elf. */
	public static final SoundEvent AMETHYST_GOLEM_CHIME = register("entity.amethyst_golem.chime");

	public static final Voice OBSIDIAN_GOLEM = voice("obsidian_golem");
	public static final SoundEvent OBSIDIAN_GOLEM_SWING = register("entity.obsidian_golem.swing");

	public static final Voice SWAMP_GOLEM = voice("swamp_golem");
	public static final SoundEvent SWAMP_GOLEM_RISE = register("entity.swamp_golem.rise");
	public static final SoundEvent SWAMP_GOLEM_ATTACK = register("entity.swamp_golem.attack");

	/** What every golem is heard doing. */
	public record Voice(SoundEvent ambient, SoundEvent hurt, SoundEvent death, SoundEvent step) {
	}

	private StonewakeSounds() {
	}

	private static Voice voice(String golem) {
		String path = "entity." + golem + ".";
		return new Voice(register(path + "ambient"), register(path + "hurt"), register(path + "death"), register(path + "step"));
	}

	private static SoundEvent register(String path) {
		var id = StonewakeMod.id(path);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** Loads this class, which registers everything above. */
	static void register() {
	}
}
