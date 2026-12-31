package com.vailor.wilds.infrastructure.pets.cats;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.pets.HuntVermin;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;

/** The big one with the ruff. Keeps house and mine free of vermin. */
public final class MaineCoon extends HouseCat {
	private static final TagKey<EntityType<?>> VERMIN = AnimalType.animalTag("maine_coons_hunt");

	public MaineCoon(EntityType<? extends MaineCoon> type, Level level) {
		super(type, level);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.3F));
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, true));
		targetSelector.addGoal(2, new HuntVermin(this, VERMIN));
	}

	@Override
	float depth() {
		return 0.85F;
	}
}
