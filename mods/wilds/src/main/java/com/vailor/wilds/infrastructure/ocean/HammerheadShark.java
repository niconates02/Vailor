package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.animal.BloodScent;
import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;

/** Schools in warm water and feeds at night. Smells blood from farthest of all, but ignores a healthy swimmer. */
public class HammerheadShark extends Shark {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT)
			.eating(Diet.hunter(30000, 2400, 4))
			.chasing(new Chase.Limits(700, 56, 60));
	private static final BloodScent NOSE = new BloodScent(20, 52);
	private static final ChargePattern.Rules ATTACK = new ChargePattern.Rules(160, 60, 80);
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("hammerhead_shark_prey");

	public HammerheadShark(EntityType<? extends HammerheadShark> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 1.2)
				.add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected BloodScent nose() {
		return NOSE;
	}

	@Override
	protected ChargePattern.Rules attack() {
		return ATTACK;
	}

	@Override
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(8, new StayWithKin(this, 7, 32));
	}
}
