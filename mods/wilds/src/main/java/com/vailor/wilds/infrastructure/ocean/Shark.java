package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.animal.BloodScent;
import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.CircleAndChargeGoal;
import com.vailor.wilds.infrastructure.kit.FollowBlood;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.level.Level;

/** What all sharks share: they swim without rest, follow blood, circle and charge, and leave when badly hurt. */
abstract class Shark extends WildAnimal {
	private static final SoundEvent BITE = AnimalType.sound("entity.shark.bite");
	private static final SoundEvent HURT = AnimalType.sound("entity.shark.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.shark.death");
	private static final float HAD_ENOUGH = 0.4F;

	protected Shark(EntityType<? extends Shark> type, Level level) {
		super(type, level);
	}

	protected abstract BloodScent nose();

	protected abstract ChargePattern.Rules attack();

	@Override
	protected Locomotion locomotion() {
		return Locomotion.SWIMMER;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new GiveWayGoal(this, 16, 1.7, other -> other instanceof Orca && !other.isBaby()));
		goalSelector.addGoal(3, new CircleAndChargeGoal(this, attack(), 1.9));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 1, 10));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new FollowBlood(this, nose()));
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && getHealth() < getMaxHealth() * HAD_ENOUGH) {
			setLastHurtByMob(null);
			giveUp();
		}
		return hurt;
	}

	@Override
	public void playAttackSound() {
		playSound(BITE);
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
