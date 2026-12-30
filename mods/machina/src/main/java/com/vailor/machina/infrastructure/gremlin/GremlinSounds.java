package com.vailor.machina.infrastructure.gremlin;

import com.vailor.machina.MachinaMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** What a gremlin is heard doing. Each is made of sounds the game has, in sounds.json. */
public final class GremlinSounds {
	public static final SoundEvent AMBIENT = register("ambient");
	public static final SoundEvent LAUGH = register("laugh");
	public static final SoundEvent HURT = register("hurt");
	public static final SoundEvent DEATH = register("death");
	/** One blow of its tool. */
	public static final SoundEvent TINKER = register("tinker");
	/** A machine gets stuck. */
	public static final SoundEvent JAM = register("jam");

	private GremlinSounds() {
	}

	private static SoundEvent register(String what) {
		var id = MachinaMod.id("entity.gremlin." + what);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** Loads this class, which registers everything above. */
	static void register() {
	}
}
