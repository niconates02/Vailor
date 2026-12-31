package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** A salmon on its way home, red all over. They come in groups, leap against the stream, and bring the bears. */
public class RedSalmon extends WildAnimal {
	/** On one stretch of river. */
	public static final int MOST_TOGETHER = 6;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final SoundEvent LEAP = AnimalType.sound("entity.red_salmon.leap");
	private long leapt = Long.MIN_VALUE / 2;

	public RedSalmon(EntityType<? extends RedSalmon> type, Level level) {
		super(type, level);
		xpReward = 1;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 3).add(Attributes.MOVEMENT_SPEED, 1.2);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.SWIMMER;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new PanicGoal(this, 1.5));
		goalSelector.addGoal(3, new LeapUpstreamGoal(this));
		goalSelector.addGoal(8, new StayWithKin(this, 2.5, 16));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 0.9, 30));
	}

	/** Whether it broke the surface within the last few ticks. Server only. */
	public boolean hasJustLeapt(int within) {
		return level().getGameTime() - leapt < within;
	}

	void leaps() {
		leapt = level().getGameTime();
		playSound(LEAP, 0.8F, 0.9F + random.nextFloat() * 0.3F);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.SALMON_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SALMON_DEATH;
	}

	@Override
	protected SoundEvent getSwimSound() {
		return SoundEvents.FISH_SWIM;
	}
}
