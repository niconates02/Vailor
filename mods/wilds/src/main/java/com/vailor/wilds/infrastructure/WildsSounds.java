package com.vailor.wilds.infrastructure;

import com.vailor.wilds.WildsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class WildsSounds {
	/** The hum of a herd at ease. Its absence is the warning. */
	public static final SoundEvent THRUMHORN_HUM = register("entity.thrumhorn.hum");
	public static final SoundEvent THRUMHORN_ALARM = register("entity.thrumhorn.alarm");
	public static final SoundEvent THRUMHORN_HURT = register("entity.thrumhorn.hurt");
	public static final SoundEvent THRUMHORN_DEATH = register("entity.thrumhorn.death");

	private WildsSounds() {
	}

	private static SoundEvent register(String path) {
		Identifier id = Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, path);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** Loads this class, which registers the sounds. */
	public static void register() {
	}
}
