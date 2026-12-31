package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Lives in small pods among the ice, and keeps a hole open to breathe. Two bulls sometimes rise and cross their tusks. */
public class Narwhal extends SeaAnimal {
	/** Looks: only bulls carry the tusk. The model leaves it off the others, and off calves. */
	public static final int BULL = 0;
	public static final int COW = 1;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final float SHARE_OF_CALVES = 0.25F;
	private static final SoundEvent CHIRP = AnimalType.sound("entity.narwhal.chirp");
	private static final SoundEvent HURT = AnimalType.sound("entity.narwhal.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.narwhal.death");

	private @Nullable CrossTusksGoal crossing;

	public Narwhal(EntityType<? extends Narwhal> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 1.1)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.SWIMMER;
	}

	/** The first two to arrive are bulls, so that they have somebody to cross tusks with. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return group.place() < 2 || random.nextInt(3) == 0 ? BULL : COW;
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AnimalGroup(SHARE_OF_CALVES) : group);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		crossing = new CrossTusksGoal(this);
		goalSelector.addGoal(4, crossing);
		goalSelector.addGoal(5, new OpenBreathingHoleGoal(this));
		goalSelector.addGoal(8, new StayWithKin(this, 8, 32));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 1, 20));
	}

	boolean hasTusk() {
		return variant() == BULL && !isBaby();
	}

	/** Meets another bull at the surface at its next chance. */
	public void crossTusks() {
		if (crossing != null) {
			crossing.ask();
		}
	}

	/** Another bull waits for it. */
	void meet(Narwhal other, Vec3 place) {
		if (crossing != null) {
			crossing.join(other, place);
		}
	}

	void chirp() {
		playSound(CHIRP, 1, getVoicePitch());
	}

	@Override
	public int getAmbientSoundInterval() {
		return 300;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isInWater() ? CHIRP : null;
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
