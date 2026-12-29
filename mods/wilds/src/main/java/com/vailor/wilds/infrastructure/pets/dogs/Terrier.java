package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.pets.HuntVermin;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;

/** Small, bold and never clean. Uncovers what is buried, and hunts vermin. */
public final class Terrier extends Dog {
	private static final TagKey<EntityType<?>> VERMIN = AnimalType.animalTag("terriers_hunt");
	private static final SoundEvent VOICE = AnimalType.sound("entity.terrier.bark");
	private static final SoundEvent HURT = AnimalType.sound("entity.terrier.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.terrier.death");

	public Terrier(EntityType<? extends Terrier> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build(12, 0.31, 4);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, true));
		goalSelector.addGoal(3, new DigUp(this));
		targetSelector.addGoal(2, new HuntVermin(this, VERMIN));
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
