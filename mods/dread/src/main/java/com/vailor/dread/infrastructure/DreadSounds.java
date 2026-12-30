package com.vailor.dread.infrastructure;

import com.vailor.dread.DreadMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;

/**
 * What the horrors sound like. All of it is the game's own sounds at other pitches, put together in
 * sounds.json. The Tarrier is dry wood and reed, the Semblant is the voices of animals gone wrong,
 * the Undermire is mud and water, the Latchwight is doors and floorboards, and the Snuffwick is embers and wax.
 *
 * <p>An {@code _under} sound is the deeper half of a pair and has no subtitle of its own.
 */
public final class DreadSounds {
	public static final SoundEvent TARRIER_CREAK = register("entity.tarrier.creak");
	public static final SoundEvent TARRIER_STEP = register("entity.tarrier.step");
	public static final SoundEvent TARRIER_STRIKE = register("entity.tarrier.strike");
	public static final SoundEvent TARRIER_HURT = register("entity.tarrier.hurt");
	public static final SoundEvent TARRIER_DEATH = register("entity.tarrier.death");

	public static final SoundEvent SEMBLANT_SHED = register("entity.semblant.shed");
	public static final SoundEvent SEMBLANT_SHED_UNDER = register("entity.semblant.shed_under");
	public static final SoundEvent SEMBLANT_VOICE = register("entity.semblant.voice");
	public static final SoundEvent SEMBLANT_STRIKE = register("entity.semblant.strike");
	public static final SoundEvent SEMBLANT_HURT = register("entity.semblant.hurt");
	public static final SoundEvent SEMBLANT_DEATH = register("entity.semblant.death");

	public static final SoundEvent UNDERMIRE_STIR = register("entity.undermire.stir");
	public static final SoundEvent UNDERMIRE_GURGLE = register("entity.undermire.gurgle");
	public static final SoundEvent UNDERMIRE_RISE = register("entity.undermire.rise");
	public static final SoundEvent UNDERMIRE_RISE_UNDER = register("entity.undermire.rise_under");
	public static final SoundEvent UNDERMIRE_SLAM = register("entity.undermire.slam");
	public static final SoundEvent UNDERMIRE_SLAM_UNDER = register("entity.undermire.slam_under");
	public static final SoundEvent UNDERMIRE_SINK = register("entity.undermire.sink");
	public static final SoundEvent UNDERMIRE_HURT = register("entity.undermire.hurt");
	public static final SoundEvent UNDERMIRE_DEATH = register("entity.undermire.death");

	public static final SoundEvent BONE_CHIME_RING = register("block.bone_chime.ring");
	public static final SoundEvent DOOR_BAR_HOLD = register("block.door_bar.hold");
	/** Half a beat. Only ever heard by whose heart it is. */
	public static final SoundEvent HEARTBEAT = register("ambient.heartbeat");

	public static final SoundEvent LATCHWIGHT_KNOCK = register("entity.latchwight.knock");
	public static final SoundEvent LATCHWIGHT_ENTER = register("entity.latchwight.enter");
	public static final SoundEvent LATCHWIGHT_ENTER_UNDER = register("entity.latchwight.enter_under");
	public static final SoundEvent LATCHWIGHT_LEAVE = register("entity.latchwight.leave");
	public static final SoundEvent LATCHWIGHT_CREAK = register("entity.latchwight.creak");
	public static final SoundEvent LATCHWIGHT_STEP = register("entity.latchwight.step");
	public static final SoundEvent LATCHWIGHT_STRIKE = register("entity.latchwight.strike");
	public static final SoundEvent LATCHWIGHT_HURT = register("entity.latchwight.hurt");
	public static final SoundEvent LATCHWIGHT_DEATH = register("entity.latchwight.death");

	public static final SoundEvent SNUFFWICK_DRAW = register("entity.snuffwick.draw");
	public static final SoundEvent SNUFFWICK_GUTTER = register("entity.snuffwick.gutter");
	public static final SoundEvent SNUFFWICK_SNUFF = register("entity.snuffwick.snuff");
	public static final SoundEvent SNUFFWICK_DRIP = register("entity.snuffwick.drip");
	public static final SoundEvent SNUFFWICK_RECOIL = register("entity.snuffwick.recoil");
	public static final SoundEvent SNUFFWICK_TOUCH = register("entity.snuffwick.touch");
	public static final SoundEvent SNUFFWICK_HURT = register("entity.snuffwick.hurt");
	public static final SoundEvent SNUFFWICK_DEATH = register("entity.snuffwick.death");

	public static final SoundEvent CORTEGE_TURN = register("entity.cortege.turn");
	public static final SoundEvent CORTEGE_FOLLOW = register("entity.cortege.follow");
	public static final SoundEvent CORTEGE_TOUCH = register("entity.cortege.touch");
	public static final SoundEvent CORTEGE_HURT = register("entity.cortege.hurt");
	public static final SoundEvent CORTEGE_FADE = register("entity.cortege.fade");

	public static final SoundEvent WIGHT_TURN = register("entity.wight.turn");
	public static final SoundEvent WIGHT_STEP = register("entity.wight.step");
	public static final SoundEvent WIGHT_STRIKE = register("entity.wight.strike");
	public static final SoundEvent WIGHT_HURT = register("entity.wight.hurt");
	public static final SoundEvent WIGHT_DEATH = register("entity.wight.death");
	public static final SoundEvent HOLLOW_VOICE_CALL = register("item.hollow_voice.call");

	private DreadSounds() {
	}

	private static SoundEvent register(String path) {
		var id = DreadMod.id(path);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** Loads this class, which registers everything above. */
	static void register() {
	}

	/** Two halves of one sound at once. */
	static void playPair(LivingEntity from, SoundEvent sound, SoundEvent under, float volume) {
		from.playSound(sound, volume, from.getVoicePitch());
		from.playSound(under, volume, from.getVoicePitch());
	}
}
