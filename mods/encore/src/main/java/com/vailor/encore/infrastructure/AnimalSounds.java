package com.vailor.encore.infrastructure;

import com.vailor.encore.EncoreMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** The voices of the real animals among the creatures of the votes. */
public final class AnimalSounds {
	public static final SoundEvent PENGUIN_BRAY = register("entity.penguin.bray");
	public static final SoundEvent PENGUIN_CHEEP = register("entity.penguin.cheep");
	public static final SoundEvent PENGUIN_HURT = register("entity.penguin.hurt");
	public static final SoundEvent PENGUIN_DEATH = register("entity.penguin.death");

	public static final SoundEvent OSTRICH_BOOM = register("entity.ostrich.boom");
	public static final SoundEvent OSTRICH_HISS = register("entity.ostrich.hiss");
	public static final SoundEvent OSTRICH_HURT = register("entity.ostrich.hurt");
	public static final SoundEvent OSTRICH_DEATH = register("entity.ostrich.death");

	public static final SoundEvent VULTURE_HISS = register("entity.vulture.hiss");
	public static final SoundEvent VULTURE_HURT = register("entity.vulture.hurt");
	public static final SoundEvent VULTURE_DEATH = register("entity.vulture.death");

	public static final SoundEvent CRAB_CLICK = register("entity.crab.click");
	public static final SoundEvent CRAB_PINCH = register("entity.crab.pinch");
	public static final SoundEvent CRAB_HURT = register("entity.crab.hurt");
	public static final SoundEvent CRAB_DEATH = register("entity.crab.death");

	private AnimalSounds() {
	}

	private static SoundEvent register(String path) {
		var id = EncoreMod.id(path);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** Loads this class, which registers everything above. */
	static void register() {
	}
}
