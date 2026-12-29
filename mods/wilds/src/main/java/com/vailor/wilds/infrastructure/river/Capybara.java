package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.river.Peace;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.HeadDownGoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.HangAtSurfaceGoal;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Bathes, dozes and gets along with everyone. Small animals come and sit on it, and whatever was angry
 * nearby forgets why.
 */
public class Capybara extends WildAnimal implements Gestures.Owner {
	private static final Habits HABITS = Habits.active(DailyRhythm.DAWN_AND_DUSK).livingWithin(24).wonBy(new Trust.Rules(4, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("capybara_food");
	private static final SoundEvent PURR = AnimalType.sound("entity.capybara.purr");
	private static final SoundEvent HURT = AnimalType.sound("entity.capybara.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.capybara.death");
	private static final int CALMS_EVERY = 10;
	private static final int GUESTS_STAY = 600;
	private static final int GUESTS_LINGER = 1200;

	private final Gestures gestures = new Gestures(this);
	/** 0 while nobody sits on it. */
	private int guestLeavesIn;

	public Capybara(EntityType<? extends Capybara> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 1.1)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.AMPHIBIOUS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	public boolean swimsWithWholeBody() {
		return false;
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(6, new HaveCompanyGoal(this));
		goalSelector.addGoal(7, new RestGoal(this, 1, 12, (level, ground) -> Spawning.isBank(level, ground, 3)
				&& level.isEmptyBlock(ground.above()) && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(8, new StayWithKin(this, 5, 20));
		goalSelector.addGoal(8, new HeadDownGoal(this, 300, 80, () -> onGround() && !isInWater() && !isOrderedToSit(), () -> { }));
		goalSelector.addGoal(9, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 0.7, 160));
		goalSelector.addGoal(10, new HangAtSurfaceGoal(this, 0.35));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (tickCount % CALMS_EVERY == 0) {
			calmDownNeighbours(level);
		}
		if (!isVehicle()) {
			guestLeavesIn = 0;
		} else if (guestLeavesIn == 0) {
			guestLeavesIn = GUESTS_STAY + random.nextInt(GUESTS_LINGER);
		} else if (--guestLeavesIn == 0 || isUnderWater()) {
			ejectPassengers();
		}
	}

	private void calmDownNeighbours(ServerLevel level) {
		for (Animal angry : level.getEntitiesOfClass(Animal.class, getBoundingBox().inflate(Peace.REACHES),
				near -> near != this && near.getTarget() != null)) {
			LivingEntity target = angry.getTarget();
			long sinceStruck = angry.getLastHurtByMob() == target
					? angry.tickCount - angry.getLastHurtByMobTimestamp() : Long.MAX_VALUE;
			if (angry instanceof TamableAnimal pet && pet.isTame() || angry instanceof WildAnimal wild && wild.isHolding()
					|| !Peace.calms(distanceTo(angry), sinceStruck)) {
				continue;
			}
			if (angry instanceof WildAnimal wild) {
				wild.giveUp();
			} else {
				angry.setTarget(null);
			}
			if (angry instanceof NeutralMob neutral) {
				neutral.stopBeingAngry();
			}
		}
	}

	/** Whoever sits on it is gone the moment there is trouble. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt) {
			ejectPassengers();
		}
		return hurt;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return PURR;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return 0.6F;
	}
}
