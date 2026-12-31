package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.HeadDownGoal;
import com.vailor.wilds.infrastructure.behaviour.ToWaterGoal;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Rests on the water, grazes on the bank and flies in a V. With goslings about, nobody gets near it unbitten. */
public class Goose extends WildAnimal implements Gestures.Owner {
	public static final int BROWN = 0;
	public static final int GREY = 1;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(48);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("goose_food");
	static final TagKey<EntityType<?>> THREATS = AnimalType.animalTag("geese_hiss_at");
	private static final double FLOCK = 24;
	private static final SoundEvent HONK = AnimalType.sound("entity.goose.honk");
	static final SoundEvent HISS = AnimalType.sound("entity.goose.hiss");
	private static final SoundEvent HURT = AnimalType.sound("entity.goose.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.goose.death");
	private final Gestures gestures = new Gestures(this);
	/** Whom it flies behind, and where in the V. Server only. */
	private @Nullable Goose ahead;
	private int place;
	private boolean flying;
	private boolean landing;
	private boolean wantsToFly;

	public Goose(EntityType<? extends Goose> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.24)
				.add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.STEP_HEIGHT, 1);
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
	public Gestures gestures() {
		return gestures;
	}

	/** A flock is of one kind. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return group.place() > 0 ? group.firstVariant() : random.nextInt(3) == 0 ? GREY : BROWN;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new GuardYoungGoal(this));
		goalSelector.addGoal(3, new SkeinGoal(this));
		goalSelector.addGoal(7, new SleepAfloat());
		goalSelector.addGoal(8, new ToWaterGoal(this, 1, 16, 200, 24));
		goalSelector.addGoal(9, new RestGoal(this, 0.9, 12, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new StayWithKin(this, 5, FLOCK));
		goalSelector.addGoal(9, new HeadDownGoal(this, 140, 70, () -> isActiveNow() && getBlockStateOn().is(BlockTags.SUBSTRATE_OVERWORLD), () -> { }));
		goalSelector.addGoal(10, new RandomStrollGoal(this, 1, 200));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	/** Drifts through the night with its head on its back. */
	private final class SleepAfloat extends Goal {
		private SleepAfloat() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return !isActiveNow() && isInWater() && !isInLove() && getRandom().nextInt(20) == 0;
		}

		@Override
		public boolean canContinueToUse() {
			return !isActiveNow() && isInWater();
		}

		@Override
		public void start() {
			getNavigation().stop();
			setResting(true);
		}

		@Override
		public void stop() {
			setResting(false);
		}
	}

	// ---- The V. Server only. ----

	/** The others around it. */
	List<Goose> flock() {
		return level().getEntitiesOfClass(Goose.class, getBoundingBox().inflate(FLOCK, 8, FLOCK), one -> one != this && one.isAlive());
	}

	public @Nullable Goose ahead() {
		return ahead;
	}

	public int place() {
		return place;
	}

	void follow(@Nullable Goose leader, int number) {
		ahead = leader;
		place = number;
	}

	public boolean isFlying() {
		return flying;
	}

	void setFlying(boolean flying) {
		this.flying = flying;
		// Its wings carry it.
		setNoGravity(flying);
		wantsToFly = false;
	}

	boolean isLanding() {
		return landing;
	}

	void setLanding(boolean landing) {
		this.landing = landing;
	}

	boolean wantsToFly() {
		return wantsToFly;
	}

	/** Takes off as soon as it can, and its flock with it. */
	public void startFlying() {
		wantsToFly = true;
	}

	void honk() {
		makeSound(HONK);
	}

	@Override
	public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
		return false;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
		if (!level().isClientSide() && ahead != null && !flying && !ahead.isFlying()) {
			ahead = null;
		}
		if (!level().isClientSide() && !flying && isNoGravity() && !isNoAi()) {
			// It was saved in the air.
			setNoGravity(false);
		}
		if (!onGround() && !flying && getDeltaMovement().y < 0 && !isInWater()) {
			setDeltaMovement(getDeltaMovement().multiply(1, 0.6, 1));
		}
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AnimalGroup(random.nextInt(3) == 0 ? 0.5F : 0) : group);
	}

	// ---- Voice ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : HONK;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
	}

	/** Heard before they are seen. */
	@Override
	protected float getSoundVolume() {
		return flying ? 1.6F : 0.8F;
	}

	@Override
	public float getVoicePitch() {
		return isBaby() ? super.getVoicePitch() * 1.5F : super.getVoicePitch();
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
