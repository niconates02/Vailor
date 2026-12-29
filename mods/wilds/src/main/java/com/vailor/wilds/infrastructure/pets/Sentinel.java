package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.domain.pets.Lookout;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

/** Watches the surroundings of a pet or a player for monsters, seen or unseen. */
public final class Sentinel {
	private static final int LOOKS_EVERY = 20;
	private static final double RANGE = 16;
	private final Lookout lookout = new Lookout();

	/** Call every tick. Warns with the kind of monster, and its voice if it has one to imitate. */
	public void watch(Entity around, BiConsumer<EntityType<?>, Optional<SoundEvent>> warn) {
		if (around.tickCount % LOOKS_EVERY != 0) {
			return;
		}
		List<LivingEntity> monsters = around.level().getEntitiesOfClass(LivingEntity.class,
				around.getBoundingBox().inflate(RANGE, RANGE / 2, RANGE), e -> e instanceof Enemy && e.isAlive());
		List<Lookout.Sighting> sightings = monsters.stream().map(e ->
				new Lookout.Sighting(EntityType.getKey(e.getType()).toString(), e.distanceTo(around))).toList();
		lookout.notice(around.level().getGameTime(), sightings).ifPresent(kind -> {
			Identifier id = Identifier.parse(kind);
			BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(type -> warn.accept(type, voiceOf(id)));
		});
	}

	/** Every mod that names its sounds the way the game does is understood. */
	private static Optional<SoundEvent> voiceOf(Identifier kind) {
		for (String call : new String[] {"ambient", "primed", "squish"}) {
			Optional<SoundEvent> voice = BuiltInRegistries.SOUND_EVENT.getOptional(
					Identifier.fromNamespaceAndPath(kind.getNamespace(), "entity." + kind.getPath() + "." + call));
			if (voice.isPresent()) {
				return voice;
			}
		}
		return Optional.empty();
	}
}
