package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Fishes at dawn and dusk and lies about on ice and beach in between. Under ice it keeps a hole open. */
public class Seal extends SeaAnimal {
	private static final Habits HABITS = Habits.active(DailyRhythm.DAWN_AND_DUSK)
			.eating(Diet.hunter(18000, 1200, 2))
			.chasing(new Chase.Limits(300, 24, 60));
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("seal_prey");
	private static final TagKey<EntityType<?>> FEARED = AnimalType.animalTag("hunts_seals");
	private static final TagKey<Item> FOOD = AnimalType.itemTag("seal_food");
	private static final int LOOKS = 3;
	private static final float SHARE_OF_PUPS = 0.25F;
	private static final SoundEvent BARK = AnimalType.sound("entity.seal.bark");
	private static final SoundEvent HURT = AnimalType.sound("entity.seal.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.seal.death");

	public Seal(EntityType<? extends Seal> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 1.2)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 3);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.AMPHIBIOUS;
	}

	/** Humps along on its belly. */
	@Override
	protected float walkSpeed() {
		return 0.09F;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	/** It makes for the water or stays put; it does not fight. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return true;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(LOOKS);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AnimalGroup(SHARE_OF_PUPS) : group);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new HaulOutGoal(this, 2, 18, other -> other.is(FEARED) && !other.isBaby()));
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.8, true));
		goalSelector.addGoal(6, new OpenBreathingHoleGoal(this));
		goalSelector.addGoal(7, new RestGoal(this, 1, 16, Waters::isShore));
		goalSelector.addGoal(8, new StayWithKin(this, 8, 24));
		goalSelector.addGoal(9, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 1, 30));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isInWater() ? null : BARK;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 300;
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
