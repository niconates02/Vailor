package com.vailor.wilds.infrastructure.pets.dogs;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** A dog with a talent of its own and no trade: it does what it does without being shown anything. */
abstract class Purebred extends Dog {
	private final Voice voice;
	private final int coats;

	Purebred(EntityType<? extends Purebred> type, Level level, Voice voice, int coats) {
		super(type, level);
		this.voice = voice;
		this.coats = coats;
	}

	@Override
	protected boolean hasTrade() {
		return false;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(coats);
	}

	@Override
	SoundEvent voice() {
		return voice.bark();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return voice.hurt();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return voice.death();
	}
}
