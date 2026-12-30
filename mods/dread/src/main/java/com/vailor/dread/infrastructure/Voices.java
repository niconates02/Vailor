package com.vailor.dread.infrastructure;

import com.vailor.dread.DreadMod;
import com.vailor.dread.infrastructure.mixin.MobVoice;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Animals' voices out of another mouth: always a little too low, and sometimes cut short. */
public final class Voices {
	/** Animals whose voices are borrowed, if they live in the place. */
	static final TagKey<EntityType<?>> BORROWED = TagKey.create(Registries.ENTITY_TYPE, DreadMod.id("wights_call_like"));
	/** No animal of full age has a voice as low as this. */
	public static final float HIGHEST = 0.76F;
	private static final float LOWEST = 0.7F;
	/** Carries 40 blocks. */
	static final float VOLUME = 2.5F;
	/** Of so many calls one is cut short. */
	private static final int CUT_ONE_IN = 3;
	private static final int CUT_AFTER = 7;
	private static final int TRIES = 4;

	/** @param cutAfter ticks after which it breaks off, or 0 if it does not */
	public record Call(EntityType<?> like, Identifier sound, float pitch, int cutAfter) {
	}

	private Voices() {
	}

	/** Some animal that lives there and has a voice, or nothing. */
	static @Nullable Mob ofThatPlace(ServerLevel level, BlockPos pos) {
		List<EntityType<?>> animals = Wardrobe.localTo(level, pos, type -> BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type).is(BORROWED));
		for (int i = 0; i < TRIES && !animals.isEmpty(); i++) {
			if (Util.getRandom(animals, level.getRandom()).create(level, EntitySpawnReason.LOAD) instanceof Mob animal && ((MobVoice) animal).vailor_dread$voice() != null) {
				return animal;
			}
		}
		return null;
	}

	/** Calls out of nowhere like some animal of that place, if there is one. For whoever holds a {@link com.vailor.dread.infrastructure.trophy.HollowVoice}. */
	public static boolean throwTo(ServerLevel level, Vec3 from) {
		Mob animal = ofThatPlace(level, BlockPos.containing(from));
		return animal != null && call(level, from, animal, SoundSource.PLAYERS) != null;
	}

	/** Calls like this animal. It comes from among the hostile sounds, which lets it be cut short without silencing a real animal. */
	static @Nullable Call call(ServerLevel level, Vec3 from, Mob like, SoundSource source) {
		SoundEvent voice = ((MobVoice) like).vailor_dread$voice();
		if (voice == null) {
			return null;
		}
		RandomSource random = level.getRandom();
		float pitch = LOWEST + random.nextFloat() * (HIGHEST - LOWEST);
		level.playSound(null, from.x, from.y, from.z, voice, source, VOLUME, pitch);
		return new Call(like.getType(), voice.location(), pitch, random.nextInt(CUT_ONE_IN) == 0 ? CUT_AFTER : 0);
	}
}
