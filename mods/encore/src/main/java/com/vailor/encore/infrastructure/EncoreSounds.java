package com.vailor.encore.infrastructure;

import com.vailor.encore.EncoreMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** All made by art/make_sounds.py. */
public final class EncoreSounds {
	public static final SoundEvent TUFF_GOLEM_WAKE = register("entity.tuff_golem.wake");
	public static final SoundEvent TUFF_GOLEM_SETTLE = register("entity.tuff_golem.settle");
	public static final SoundEvent TUFF_GOLEM_NOD = register("entity.tuff_golem.nod");
	public static final SoundEvent TUFF_GOLEM_TAKE = register("entity.tuff_golem.take");
	public static final SoundEvent TUFF_GOLEM_GIVE = register("entity.tuff_golem.give");
	public static final SoundEvent TUFF_GOLEM_STEP = register("entity.tuff_golem.step");
	public static final SoundEvent TUFF_GOLEM_HURT = register("entity.tuff_golem.hurt");
	public static final SoundEvent TUFF_GOLEM_DEATH = register("entity.tuff_golem.death");

	public static final SoundEvent GLARE_AMBIENT = register("entity.glare.ambient");
	public static final SoundEvent GLARE_GRUMBLE = register("entity.glare.grumble");
	public static final SoundEvent GLARE_EAT = register("entity.glare.eat");
	public static final SoundEvent GLARE_HURT = register("entity.glare.hurt");
	public static final SoundEvent GLARE_DEATH = register("entity.glare.death");

	public static final SoundEvent MOOBLOOM_AMBIENT = register("entity.moobloom.ambient");
	public static final SoundEvent MOOBLOOM_BLOOM = register("entity.moobloom.bloom");
	public static final SoundEvent MOOBLOOM_SHEAR = register("entity.moobloom.shear");
	public static final SoundEvent MOOBLOOM_HURT = register("entity.moobloom.hurt");
	public static final SoundEvent MOOBLOOM_DEATH = register("entity.moobloom.death");

	public static final SoundEvent RASCAL_GIGGLE = register("entity.rascal.giggle");
	public static final SoundEvent RASCAL_TELL = register("entity.rascal.tell");
	public static final SoundEvent RASCAL_FOUND = register("entity.rascal.found");
	public static final SoundEvent RASCAL_PRESENT = register("entity.rascal.present");
	public static final SoundEvent RASCAL_HURT = register("entity.rascal.hurt");
	public static final SoundEvent RASCAL_DEATH = register("entity.rascal.death");

	public static final SoundEvent MEERKAT_AMBIENT = register("entity.meerkat.ambient");
	public static final SoundEvent MEERKAT_ALARM = register("entity.meerkat.alarm");
	public static final SoundEvent MEERKAT_DIG = register("entity.meerkat.dig");
	public static final SoundEvent MEERKAT_EAT = register("entity.meerkat.eat");
	public static final SoundEvent MEERKAT_HURT = register("entity.meerkat.hurt");
	public static final SoundEvent MEERKAT_DEATH = register("entity.meerkat.death");

	public static final SoundEvent ICEOLOGER_AMBIENT = register("entity.iceologer.ambient");
	public static final SoundEvent ICEOLOGER_CAST = register("entity.iceologer.cast");
	public static final SoundEvent ICEOLOGER_ICE_RISE = register("entity.iceologer.ice_rise");
	public static final SoundEvent ICEOLOGER_ICE_CRACK = register("entity.iceologer.ice_crack");
	public static final SoundEvent ICEOLOGER_ICE_FALL = register("entity.iceologer.ice_fall");
	public static final SoundEvent ICEOLOGER_ICE_BREAK = register("entity.iceologer.ice_break");
	public static final SoundEvent ICEOLOGER_HURT = register("entity.iceologer.hurt");
	public static final SoundEvent ICEOLOGER_DEATH = register("entity.iceologer.death");

	public static final SoundEvent WILDFIRE_AMBIENT = register("entity.wildfire.ambient");
	public static final SoundEvent WILDFIRE_CALL = register("entity.wildfire.call");
	public static final SoundEvent WILDFIRE_CLANG = register("entity.wildfire.clang");
	public static final SoundEvent WILDFIRE_SHIELD_BREAK = register("entity.wildfire.shield_break");
	public static final SoundEvent WILDFIRE_REEL = register("entity.wildfire.reel");
	public static final SoundEvent WILDFIRE_WARN_WAVE = register("entity.wildfire.warn_wave");
	public static final SoundEvent WILDFIRE_WAVE = register("entity.wildfire.wave");
	public static final SoundEvent WILDFIRE_WARN_VOLLEY = register("entity.wildfire.warn_volley");
	public static final SoundEvent WILDFIRE_SHOOT = register("entity.wildfire.shoot");
	public static final SoundEvent WILDFIRE_HURT = register("entity.wildfire.hurt");
	public static final SoundEvent WILDFIRE_DEATH = register("entity.wildfire.death");

	public static final SoundEvent BARNACLE_AMBIENT = register("entity.barnacle.ambient");
	public static final SoundEvent BARNACLE_GAPE = register("entity.barnacle.gape");
	public static final SoundEvent BARNACLE_LASH = register("entity.barnacle.lash");
	public static final SoundEvent BARNACLE_CATCH = register("entity.barnacle.catch");
	public static final SoundEvent BARNACLE_SNAP = register("entity.barnacle.snap");
	public static final SoundEvent BARNACLE_BITE = register("entity.barnacle.bite");
	public static final SoundEvent BARNACLE_HURT = register("entity.barnacle.hurt");
	public static final SoundEvent BARNACLE_DEATH = register("entity.barnacle.death");

	public static final SoundEvent GREAT_HUNGER_AMBIENT = register("entity.great_hunger.ambient");
	public static final SoundEvent GREAT_HUNGER_GAPE = register("entity.great_hunger.gape");
	public static final SoundEvent GREAT_HUNGER_SNAP = register("entity.great_hunger.snap");
	public static final SoundEvent GREAT_HUNGER_CHEW = register("entity.great_hunger.chew");
	public static final SoundEvent GREAT_HUNGER_BURP = register("entity.great_hunger.burp");
	public static final SoundEvent GREAT_HUNGER_HURT = register("entity.great_hunger.hurt");
	public static final SoundEvent GREAT_HUNGER_DEATH = register("entity.great_hunger.death");

	public static final SoundEvent TERMITE_AMBIENT = register("entity.termite.ambient");
	public static final SoundEvent TERMITE_GNAW = register("entity.termite.gnaw");
	public static final SoundEvent TERMITE_STORE = register("entity.termite.store");
	public static final SoundEvent TERMITE_HURT = register("entity.termite.hurt");
	public static final SoundEvent TERMITE_DEATH = register("entity.termite.death");

	public static final SoundEvent FIREFLY_AMBIENT = register("entity.firefly.ambient");
	public static final SoundEvent FIREFLY_HURT = register("entity.firefly.hurt");
	public static final SoundEvent FIREFLY_CATCH = register("entity.firefly.catch");
	public static final SoundEvent FIREFLY_RELEASE = register("entity.firefly.release");

	private EncoreSounds() {
	}

	private static SoundEvent register(String path) {
		var id = EncoreMod.id(path);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** Loads this class, which registers everything above. */
	static void register() {
	}
}
