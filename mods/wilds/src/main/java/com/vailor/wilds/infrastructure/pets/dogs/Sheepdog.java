package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/** Quick and light. Gathers farm animals and brings them to its owner. */
public final class Sheepdog extends Dog {
	private static final TagKey<EntityType<?>> FLOCK = AnimalType.animalTag("sheepdogs_gather");
	private static final SoundEvent VOICE = AnimalType.sound("entity.sheepdog.bark");
	private static final SoundEvent HURT = AnimalType.sound("entity.sheepdog.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.sheepdog.death");

	public Sheepdog(EntityType<? extends Sheepdog> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build(16, 0.34, 2);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new GatherFlock(this, FLOCK));
	}

	@Override
	SoundEvent voice() {
		return VOICE;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}
}
