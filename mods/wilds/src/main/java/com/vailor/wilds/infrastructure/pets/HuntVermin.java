package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.infrastructure.kit.FairGame;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.function.BooleanSupplier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;

/** A tame pet goes for vermin it sees. Never for anything that belongs to someone, whatever the tag says. */
public final class HuntVermin extends NearestAttackableTargetGoal<LivingEntity> {
	private static final int LOOKS_EVERY = 20;

	public HuntVermin(WildAnimal pet, TagKey<EntityType<?>> vermin) {
		this(pet, vermin, () -> true);
	}

	/** @param eager whether it is in the mood for it now */
	public HuntVermin(WildAnimal pet, TagKey<EntityType<?>> vermin, BooleanSupplier eager) {
		super(pet, LivingEntity.class, LOOKS_EVERY, true, false, (target, level) -> target.is(vermin) && eager.getAsBoolean() && pet.isTame()
				&& !pet.isBaby() && !pet.isOrderedToSit() && !pet.isResting() && !pet.isLeashed()
				&& pet.isWithinHome(target.blockPosition()) && !FairGame.isKept(target));
	}

	/** Lets it go at the edge of its home, and when it is told to sit. */
	@Override
	public boolean canContinueToUse() {
		return super.canContinueToUse() && mob.getTarget() != null && mob.isWithinHome(mob.getTarget().blockPosition())
				&& !(mob instanceof WildAnimal pet && pet.isOrderedToSit());
	}
}
