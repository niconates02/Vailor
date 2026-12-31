package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Skims the waves, falls on a fish with folded wings, and sits on the beach with its pouch full before it swallows. */
public class Pelican extends CoastBird {
	public static final int WHITE = 0;
	public static final int BROWN = 1;
	/** Ticks a fish keeps it fed. */
	private static final int MEAL = 6000;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).eating(Diet.hunter(MEAL, 300, 2)).livingWithin(48);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("pelican_food");
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("pelican_prey");
	private static final EntityDataAccessor<Boolean> FULL = SynchedEntityData.defineId(Pelican.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DIVING = SynchedEntityData.defineId(Pelican.class, EntityDataSerializers.BOOLEAN);
	private static final SoundEvent GRUNT = AnimalType.sound("entity.pelican.grunt");
	private static final SoundEvent HURT = AnimalType.sound("entity.pelican.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.pelican.death");
	private final Eased pouch = new Eased(0.12F);
	private final Eased dive = new Eased(0.16F);

	public Pelican(EntityType<? extends Pelican> type, Level level) {
		super(type, level, 0.1F);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.18)
				.add(Attributes.FLYING_SPEED, 0.85).add(Attributes.STEP_HEIGHT, 1).add(Attributes.FOLLOW_RANGE, 24);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	/** Those that come together are of one kind. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return group.place() > 0 ? group.firstVariant() : random.nextInt(3) == 0 ? BROWN : WHITE;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new FlyOffGoal(this, false));
		goalSelector.addGoal(3, new FishGoal(this));
		goalSelector.addGoal(7, new SettleGoal(this, 700));
		goalSelector.addGoal(8, new ComeAshoreGoal(this));
		goalSelector.addGoal(8, new WheelGoal(this, 9, 1.4, 700, 220, this::overTheWaves));
		goalSelector.addGoal(9, new WalkTheBeachGoal(this, 0.7, 200));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	private @Nullable Vec3 overTheWaves() {
		BlockPos water = Shore.openWater(this, 8, 18);
		return water == null ? null : Vec3.atCenterOf(water);
	}

	Diet meal() {
		return HABITS.diet();
	}

	// ---- Pouch and dive ----

	public boolean isFull() {
		return entityData.get(FULL);
	}

	void setFull(boolean full) {
		entityData.set(FULL, full);
	}

	public boolean isDiving() {
		return entityData.get(DIVING);
	}

	void setDiving(boolean diving) {
		entityData.set(DIVING, diving);
	}

	/** How full its pouch is, 0 to 1. Client only. */
	public float pouch(float partialTick) {
		return pouch.at(partialTick);
	}

	/** How far it has folded its wings to fall, 0 to 1. Client only. */
	public float dive(float partialTick) {
		return dive.at(partialTick);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			pouch.tick(isFull());
			dive.tick(isDiving());
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(FULL, false);
		data.define(DIVING, false);
	}

	// ---- Voice ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() || isFull() || !onGround() ? null : GRUNT;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 600;
	}

	@Override
	protected float getSoundVolume() {
		return 0.7F;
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
