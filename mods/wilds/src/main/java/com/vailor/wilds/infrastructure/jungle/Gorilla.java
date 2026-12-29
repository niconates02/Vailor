package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.Posing;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** A peaceful family of leaf eaters. Its silverback drives off whoever comes too close, mostly by show. */
public class Gorilla extends WildAnimal implements Posing {
	/** Look 1, the grown male that leads and guards a family. */
	public static final int SILVERBACK = 1;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(24)
			.chasing(new Chase.Limits(400, 24, 60));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("gorilla_food");
	private static final EntityDataAccessor<Boolean> BEATING =
			SynchedEntityData.defineId(Gorilla.class, EntityDataSerializers.BOOLEAN);

	static final SoundEvent CHEST_BEAT = AnimalType.sound("entity.gorilla.chest_beat");
	static final SoundEvent ROAR = AnimalType.sound("entity.gorilla.roar");
	private static final SoundEvent GRUNT = AnimalType.sound("entity.gorilla.grunt");
	private static final SoundEvent HURT = AnimalType.sound("entity.gorilla.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.gorilla.death");

	public Gorilla(EntityType<? extends Gorilla> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.24)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ATTACK_KNOCKBACK, 1.6)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	public boolean isSilverback() {
		return variant() == SILVERBACK && !isBaby();
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		// A silverback stands its ground; the others run as any grazer does.
		goalSelector.removeAllGoals(goal -> goal instanceof PanicGoal);
		goalSelector.addGoal(1, new PanicGoal(this, 1.5) {
			@Override
			protected boolean shouldPanic() {
				return !isSilverback() && super.shouldPanic();
			}
		});
		goalSelector.addGoal(3, new BluffCharge(this));
		goalSelector.addGoal(7, new RestGoal(this, 1, 10, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new StayWithKin(this, 6, 20));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
	}

	/** The first of a group leads it. One that comes alone may be either. */
	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		boolean inGroup = reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION;
		boolean leads = inGroup ? group == null : level.getRandom().nextBoolean();
		SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group);
		setVariant(leads && !isBaby() ? SILVERBACK : 0);
		return result;
	}

	/** A family that lost its leader gets a new one when the next young grows up. */
	@Override
	protected void ageBoundaryReached() {
		super.ageBoundaryReached();
		if (!isBaby() && !level().isClientSide()) {
			boolean led = level().getEntitiesOfClass(Gorilla.class, getBoundingBox().inflate(24), Gorilla::isSilverback)
					.stream().anyMatch(other -> other != this);
			setVariant(led ? 0 : SILVERBACK);
		}
	}

	void setBeating(boolean beating) {
		entityData.set(BEATING, beating);
	}

	/** Standing up to beat its chest. */
	@Override
	public boolean isPosing() {
		return entityData.get(BEATING);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(BEATING, false);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : GRUNT;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 360;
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
