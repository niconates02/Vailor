package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.ocean.Rescue;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.CircleAndChargeGoal;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/**
 * Lives in a pod that hunts together and shares what it catches. Sharks give way to it. It never
 * starts anything with a player, and brings one who is drowning up for air.
 */
public class Orca extends SeaAnimal {
	/** Looks: cows and young bulls, and the one bull of the pod with his tall fin. */
	public static final int COW = 0;
	public static final int BULL = 1;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS)
			.eating(Diet.hunter(24000, 1800, 2))
			.chasing(new Chase.Limits(700, 56, 60));
	private static final ChargePattern.Rules ATTACK = new ChargePattern.Rules(80, 60, 60);
	private static final Rescue RESCUE = new Rescue(0.6, 400, 60, 1200);
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("orca_prey");
	private static final double POD = 40;
	private static final float SHARE_OF_YOUNG = 0.3F;
	private static final SoundEvent CALL = AnimalType.sound("entity.orca.call");
	private static final SoundEvent HURT = AnimalType.sound("entity.orca.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.orca.death");

	private @Nullable LeapGoal leap;

	public Orca(EntityType<? extends Orca> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.MOVEMENT_SPEED, 1.2)
				.add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 36).add(Attributes.KNOCKBACK_RESISTANCE, 0.7);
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
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	/** The oldest cow leads and arrives first. The second is the bull. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return group.place() == 1 ? BULL : COW;
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		SpawnGroupData pod = super.finalizeSpawn(level, difficulty, reason, group == null ? new AnimalGroup(SHARE_OF_YOUNG) : group);
		if (variant() == BULL) {
			setAge(0);
		}
		return pod;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		leap = new LeapGoal(this, 1800, 0.75, 0.35, 3);
		goalSelector.addGoal(1, new LiftSwimmerGoal(this, RESCUE));
		goalSelector.addGoal(3, new CircleAndChargeGoal(this, ATTACK, 2));
		goalSelector.addGoal(5, leap);
		goalSelector.addGoal(8, new StayWithKin(this, 9, POD));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 1, 10));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new JoinTheHuntGoal(this));
	}

	/** The others nearby. */
	List<Orca> pod() {
		return level().getEntitiesOfClass(Orca.class, getBoundingBox().inflate(POD, POD / 2, POD), e -> e != this && e.isAlive());
	}

	/** Leaps at its next chance. */
	public void leap() {
		if (leap != null) {
			leap.ask();
		}
	}

	/** Everyone eats. */
	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		if (entity.is(PREY)) {
			long later = level.getGameTime() + HABITS.diet().mealLasts();
			pod().forEach(other -> other.setAppetite(new Appetite(later)));
		}
		return super.killedEntity(level, entity, source);
	}

	@Override
	public int getAmbientSoundInterval() {
		return 300;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return isInWater() ? CALL : null;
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
