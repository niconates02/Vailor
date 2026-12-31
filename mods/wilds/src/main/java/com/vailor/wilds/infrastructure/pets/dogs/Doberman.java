package com.vailor.wilds.infrastructure.pets.dogs;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;

/** Lean and watchful. Told to stay home, it guards that home against monsters. */
public final class Doberman extends Purebred {
	private static final Voice VOICE = Voice.of("doberman");

	public Doberman(EntityType<? extends Doberman> type, Level level) {
		super(type, level, VOICE, 3);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build(26, 0.34, 5);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, true));
		targetSelector.addGoal(1, new GuardHome(this));
	}
}
