package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** All nose and ears. Shown a food or a drop, it leads to the animal that eats or leaves it. */
public final class Hound extends Dog {
	private static final SoundEvent VOICE = AnimalType.sound("entity.hound.bark");
	private static final SoundEvent HURT = AnimalType.sound("entity.hound.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.hound.death");

	public Hound(EntityType<? extends Hound> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build(18, 0.3, 2).add(Attributes.FOLLOW_RANGE, 48);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new FollowScent(this));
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
