package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.animal.BloodScent;
import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Attacks;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Hunts alone by day. When hungry it will try a swimmer that is not even bleeding.
 * In warm seas a tiger shark takes its place, with the same ways.
 */
public class GreatWhiteShark extends Shark {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY)
			.eating(Diet.hunter(24000, 3000, 3))
			.chasing(new Chase.Limits(700, 48, 60));
	private static final BloodScent NOSE = new BloodScent(12, 40);
	private static final ChargePattern.Rules ATTACK = new ChargePattern.Rules(120, 70, 60);
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("great_white_shark_prey");
	private static final double CURIOUS_WITHIN = 14;
	public static final int GREAT_WHITE = 0;
	public static final int TIGER = 1;
	private static final Component TIGER_NAME = Component.translatable("entity.vailor_wilds.tiger_shark");

	public GreatWhiteShark(EntityType<? extends GreatWhiteShark> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 1.1)
				.add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return level.getBiome(blockPosition()).is(Waters.WARM) ? TIGER : GREAT_WHITE;
	}

	@Override
	protected Component getTypeName() {
		return variant() == TIGER ? TIGER_NAME : super.getTypeName();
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
		targetSelector.addGoal(4, Attacks.players(this, player -> isHungry() && isActiveNow() && player.isInWater()
				&& !player.isPassenger() && distanceTo(player) < CURIOUS_WITHIN));
	}
}
